package studentplanner.console

import studentplanner.domain.*
import studentplanner.services.*
import studentplanner.io.*
import scala.io.StdIn
import java.time.LocalDateTime
import java.time.format.{DateTimeFormatter, DateTimeParseException}

// Консольный интерфейс

object ConsoleUI:
  private val dateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")

  def run(): Unit =
    println("Добро пожаловать в Ежедневник студента!")
    println(s"Текущее время: ${LocalDateTime.now().format(dateFormatter)}")
    println()

    val savedEvents = Storage.autoLoad()
    var calendar = Calendar.withDefaultGroups

    savedEvents.foreach { event =>
      calendar = calendar.addEvent(event)
    }

    NotificationService.displayNotifications(calendar.allEvents)

    def loop(cal: Calendar): Unit =
      showMainMenu()
      val choice = readInt()

      choice match
        case 1 => // Добавить событие
          val newCal = addEventMenu(cal)
          Storage.autoSave(newCal.allEvents)
          loop(newCal)

        case 2 => // Просмотреть календарь
          viewCalendarMenu(cal)
          pause()
          loop(cal)

        case 3 => // Проверить уведомления
          NotificationService.displayNotifications(cal.allEvents)
          pause()
          loop(cal)

        case 4 => // Настройки
          val newCal = settingsMenu(cal)
          loop(newCal)

        case 5 => // Добавить демо-события
          val newCal = addDemoEvents(cal)
          Storage.autoSave(newCal.allEvents)
          loop(newCal)

        case 6 => // Сохранить данные
          Storage.autoSave(cal.allEvents)
          pause()
          loop(cal)

        case 0 => // Выход
          Storage.autoSave(cal.allEvents)
          println("До свидания! Спасибо за использование Ежедневника студента!")

        case _ =>
          println("Неверный выбор. Попробуйте снова.")
          pause()
          loop(cal)

    loop(calendar)

  private def showMainMenu(): Unit =
    println("\n" + "=" * 50)
    println("ГЛАВНОЕ МЕНЮ")
    println("=" * 50)
    println("1. Добавить событие")
    println("2. Просмотреть календарь")
    println("3. Проверить уведомления")
    println("4. Настройки")
    println("5. Добавить демо-события")
    println("6. Сохранить данные")
    println("0. Выход")
    println("=" * 50)
    print("Выберите действие: ")

  private def addEventMenu(calendar: Calendar): Calendar =
    println("\nДОБАВЛЕНИЕ СОБЫТИЯ")
    println("-" * 30)
    println("1. Учебное занятие")
    println("2. Встреча")
    println("3. Напоминание")
    print("Выберите тип события: ")

    val eventType = readInt()
    val eventOpt = eventType match
      case 1 => Some(createClassEvent())
      case 2 => Some(createMeetingEvent())
      case 3 => Some(createReminderEvent())
      case _ =>
        println("Неверный тип события.")
        None

    eventOpt match
      case Some(event) =>
        val conflictHandler: List[Event] => Unit = conflicts =>
          println(s"\nПредупреждение: обнаружено конфликтов: ${conflicts.length}")
          conflicts.foreach { c =>
            println(s"  - ${c.title} (${c.startTime.format(dateFormatter)})")
          }
          println()

        val newCal = calendar.addEvent(event, conflictHandler)
        println("Событие успешно добавлено!")
        newCal

      case None => calendar

  private def createClassEvent(): Event =
    print("Название занятия: ")
    val title = StdIn.readLine()

    val startTime = readDateTime("Дата и время начала (dd.MM.yyyy HH:mm)")
    val endTime = readDateTime("Дата и время окончания (dd.MM.yyyy HH:mm)")

    print("Место проведения: ")
    val location = StdIn.readLine()

    print("Описание: ")
    val description = StdIn.readLine()

    print("Предмет: ")
    val subject = StdIn.readLine()

    print("Преподаватель: ")
    val teacher = StdIn.readLine()

    Event.createClass(title, startTime, endTime, location, description, subject, teacher)

  private def createMeetingEvent(): Event =
    print("Название встречи: ")
    val title = StdIn.readLine()

    val startTime = readDateTime("Дата и время начала (dd.MM.yyyy HH:mm)")
    val endTime = readDateTime("Дата и время окончания (dd.MM.yyyy HH:mm)")

    print("Место проведения: ")
    val location = StdIn.readLine()

    print("Описание: ")
    val description = StdIn.readLine()

    print("Введите участников через запятую: ")
    val participantsStr = StdIn.readLine()
    val participants = participantsStr.split(",").map(_.trim).toList

    Event.createMeeting(title, startTime, endTime, location, description, participants)

  private def createReminderEvent(): Event =
    print("Название напоминания: ")
    val title = StdIn.readLine()

    val startTime = readDateTime("Дата и время напоминания (dd.MM.yyyy HH:mm)")
    val endTime = startTime.plusMinutes(30)

    print("Описание: ")
    val description = StdIn.readLine()

    print("За сколько минут напомнить (по умолчанию 15): ")
    val minutesStr = StdIn.readLine()
    val reminderMinutes = if minutesStr.isEmpty then 15 else minutesStr.toIntOption.getOrElse(15)

    Event.createReminder(title, startTime, endTime, "", description, reminderMinutes)

  private def viewCalendarMenu(calendar: Calendar): Unit =
    println("\nПРОСМОТР КАЛЕНДАРЯ")
    println("-" * 30)
    println("1. Простой вид")
    println("2. Детальный вид")
    print("Выберите вид: ")

    readInt() match
      case 1 => calendar.display()
      case 2 =>
        given EventFormatter[String] = EventFormatter.given_EventFormatter_String
        calendar.displayDetailed()
      case _ => println("Неверный выбор.")

  private def settingsMenu(calendar: Calendar): Calendar =
    println("\nНАСТРОЙКИ")
    println("-" * 30)
    println("1. Стратегия проверки конфликтов")
    println("2. Стратегия временных интервалов")
    print("Выберите настройку: ")

    readInt() match
      case 1 =>
        println("Выберите стратегию проверки конфликтов:")
        println("1. Строгая (точное пересечение)")
        println("2. Мягкая (с 15-минутным буфером)")
        print("Ваш выбор: ")

        readInt() match
          case 1 =>
            println("Установлена строгая стратегия проверки конфликтов.")
            calendar.withConflictStrategy(ConflictStrategies.strict)
          case 2 =>
            println("Установлена мягкая стратегия проверки конфликтов.")
            calendar.withConflictStrategy(ConflictStrategies.soft)
          case _ =>
            println("Неверный выбор.")
            calendar

      case 2 =>
        println("Выберите стратегию временных интервалов:")
        println("1. Фиксированный интервал")
        println("2. Динамический интервал")
        print("Ваш выбор: ")

        readInt() match
          case 1 =>
            println("Установлена стратегия фиксированного интервала.")
            calendar.withTimeIntervalStrategy(TimeIntervalStrategies.fixed)
          case 2 =>
            println("Установлена стратегия динамического интервала.")
            calendar.withTimeIntervalStrategy(TimeIntervalStrategies.dynamic(1.2))
          case _ =>
            println("Неверный выбор.")
            calendar

      case _ =>
        println("Неверный выбор.")
        calendar

  private def addDemoEvents(calendar: Calendar): Calendar =
    println("\nДОБАВЛЕНИЕ ДЕМО-СОБЫТИЙ")
    println("-" * 30)

    val now = LocalDateTime.now()

    val class1 = Event.createClass(
      "Лекция по ООП",
      now.plusHours(2),
      now.plusHours(4),
      "Аудитория 301, Главный корпус",
      "Разбор паттернов проектирования GoF",
      "Объектно-ориентированное программирование",
      "Доц. Петров В.А."
    )

    val meeting = Event.createMeeting(
      "Встреча с научным руководителем",
      now.plusHours(1),
      now.plusHours(2),
      "Кабинет 405, Научный корпус",
      "Обсуждение курсовой работы",
      List("Иванов И.И.", "Сидоров С.С.", "Козлов К.К.")
    )

    val reminder = Event.createReminder(
      "Сдать лабораторную работу по Scala",
      now.plusDays(1).withHour(18).withMinute(0),
      now.plusDays(1).withHour(18).withMinute(30),
      "",
      "Не забыть сдать работу по функциональному программированию до дедлайна",
      60
    )

    val newCal = calendar
      .addEvent(class1)
      .addEvent(meeting)
      .addEvent(reminder)

    println("Демонстрационные события добавлены.")
    newCal

  private def readInt(): Int =
    try StdIn.readLine().toInt
    catch case _: Exception => -1

  private def readDateTime(prompt: String): LocalDateTime =
    def loop(): LocalDateTime =
      try
        print(s"$prompt: ")
        LocalDateTime.parse(StdIn.readLine(), dateFormatter)
      catch
        case _: DateTimeParseException =>
          println("Неверный формат даты. Используйте dd.MM.yyyy HH:mm")
          loop()

    loop()

  private def pause(): Unit =
    println("\nНажмите Enter для продолжения...")
    StdIn.readLine()
