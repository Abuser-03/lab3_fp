package studentplanner.domain

import java.time.LocalDateTime

// Проверка конфликтов событий
type ConflictStrategy = (Event, Event) => Boolean

object ConflictStrategies:
  // Строгая проверка
  val strict: ConflictStrategy = (event1, event2) =>
    val start1 = event1.startTime
    val end1 = event1.endTime
    val start2 = event2.startTime
    val end2 = event2.endTime

    start1.isBefore(end2) && start2.isBefore(end1)

  // С буфером 15 минут
  val soft: ConflictStrategy = (event1, event2) =>
    val bufferMinutes = 15
    val start1 = event1.startTime.minusMinutes(bufferMinutes)
    val end1 = event1.endTime.plusMinutes(bufferMinutes)
    val start2 = event2.startTime.minusMinutes(bufferMinutes)
    val end2 = event2.endTime.plusMinutes(bufferMinutes)

    start1.isBefore(end2) && start2.isBefore(end1)

  // С настраиваемым буфером
  def withBuffer(bufferMinutes: Int): ConflictStrategy = (event1, event2) =>
    val start1 = event1.startTime.minusMinutes(bufferMinutes)
    val end1 = event1.endTime.plusMinutes(bufferMinutes)
    val start2 = event2.startTime.minusMinutes(bufferMinutes)
    val end2 = event2.endTime.plusMinutes(bufferMinutes)

    start1.isBefore(end2) && start2.isBefore(end1)

// Стратегии генерации временных интервалов
type TimeIntervalStrategy = (LocalDateTime, LocalDateTime, Int) => List[LocalDateTime]

object TimeIntervalStrategies:
  val fixed: TimeIntervalStrategy = (start, end, intervalMinutes) =>
    def generate(current: LocalDateTime, acc: List[LocalDateTime]): List[LocalDateTime] =
      if current.isAfter(end) then acc.reverse
      else generate(current.plusMinutes(intervalMinutes), current :: acc)

    generate(start, Nil)

  def dynamic(multiplier: Double): TimeIntervalStrategy = (start, end, baseInterval) =>
    def generate(current: LocalDateTime, interval: Int, acc: List[LocalDateTime]): List[LocalDateTime] =
      if current.isAfter(end) then acc.reverse
      else
        val nextInterval = (interval * multiplier).toInt
        generate(current.plusMinutes(interval), nextInterval, current :: acc)

    generate(start, baseInterval, Nil)

// Ленивые версии с LazyList - вычисляются по требованию
type LazyTimeIntervalStrategy = (LocalDateTime, LocalDateTime, Int) => LazyList[LocalDateTime]

object LazyTimeIntervalStrategies:
  val fixed: LazyTimeIntervalStrategy = (start, end, intervalMinutes) =>
    def generate(current: LocalDateTime): LazyList[LocalDateTime] =
      if current.isAfter(end) then LazyList.empty
      else current #:: generate(current.plusMinutes(intervalMinutes))

    generate(start)

  def dynamic(multiplier: Double): LazyTimeIntervalStrategy = (start, end, baseInterval) =>
    def generate(current: LocalDateTime, interval: Int): LazyList[LocalDateTime] =
      if current.isAfter(end) then LazyList.empty
      else current #:: generate(current.plusMinutes(interval), (interval * multiplier).toInt)

    generate(start, baseInterval)

  // Бесконечная последовательность - можно брать сколько угодно элементов
  def infinite(intervalMinutes: Int): LocalDateTime => LazyList[LocalDateTime] = start =>
    def generate(current: LocalDateTime): LazyList[LocalDateTime] =
      current #:: generate(current.plusMinutes(intervalMinutes))

    generate(start)

// Форматирование событий
trait EventFormatter[A]:
  def format(event: Event): A

object EventFormatter:
  given EventFormatter[String] with
    def format(event: Event): String =
      import java.time.format.DateTimeFormatter
      val formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")

      event match
        case Event.ClassEvent(title, start, end, loc, desc, subj, teacher) =>
          s"""
             |Занятие: $title
             |  Время: ${start.format(formatter)} - ${end.format(formatter)}
             |  Предмет: $subj
             |  Преподаватель: $teacher
             |  Место: ${if loc.isEmpty then "не указано" else loc}
             |  Описание: $desc
             |""".stripMargin

        case Event.MeetingEvent(title, start, end, loc, desc, participants) =>
          s"""
             |Встреча: $title
             |  Время: ${start.format(formatter)} - ${end.format(formatter)}
             |  Участники: ${participants.mkString(", ")}
             |  Место: ${if loc.isEmpty then "не указано" else loc}
             |  Описание: $desc
             |""".stripMargin

        case Event.ReminderEvent(title, start, end, loc, desc, reminderMin) =>
          s"""
             |Напоминание: $title
             |  Время: ${start.format(formatter)}
             |  Напомнить за: $reminderMin минут
             |  Описание: $desc
             |""".stripMargin

  def format[A](event: Event)(using formatter: EventFormatter[A]): A =
    formatter.format(event)
