package studentplanner

import studentplanner.domain.*
import studentplanner.services.*
import studentplanner.services.NotificationService.NotificationHandler
import studentplanner.io.*
import java.time.LocalDateTime
import java.time.LocalDate

// Демонстрация планера

@main def demo(): Unit =
  println("=" * 60)
  println("ДЕМОНСТРАЦИЯ ЕЖЕДНЕВНИКА СТУДЕНТА")
  println("=" * 60)
  println()

  println("1. СОЗДАНИЕ СОБЫТИЙ")
  println("-" * 60)

  val now = LocalDateTime.now()

  val lecture = Event.createClass(
    title = "Лекция по функциональному программированию",
    startTime = now.plusHours(2),
    endTime = now.plusHours(4),
    location = "Аудитория 301, Главный корпус",
    description = "Изучение монад и функторов",
    subject = "Функциональное программирование",
    teacher = "Проф. Иванов И.И."
  )

  val meeting = Event.createMeeting(
    title = "Встреча проектной группы",
    startTime = now.plusHours(1),
    endTime = now.plusHours(2),
    location = "Онлайн (Zoom)",
    description = "Обсуждение архитектуры проекта",
    participants = List("Петров П.П.", "Сидоров С.С.", "Козлов К.К.")
  )

  val reminder = Event.createReminder(
    title = "Сдать лабораторную работу",
    startTime = now.plusDays(1).withHour(18).withMinute(0),
    endTime = now.plusDays(1).withHour(18).withMinute(30),
    description = "Не забыть сдать работу по Scala до дедлайна",
    reminderMinutes = 60
  )

  println(s"✓ Создано занятие: ${lecture.title}")
  println(s"✓ Создана встреча: ${meeting.title}")
  println(s"✓ Создано напоминание: ${reminder.title}")
  println()

  println("2. ОПИСАНИЕ СОБЫТИЙ")
  println("-" * 60)

  def describeEvent(event: Event): String = event match
    case Event.ClassEvent(title, _, _, _, _, subject, teacher) =>
      s"Занятие '$title' по предмету '$subject' у преподавателя $teacher"
    case Event.MeetingEvent(title, _, _, _, _, participants) =>
      s"Встреча '$title' с ${participants.length} участниками: ${participants.mkString(", ")}"
    case Event.ReminderEvent(title, _, _, _, _, reminderMin) =>
      s"Напоминание '$title' за $reminderMin минут"

  List(lecture, meeting, reminder).foreach { event =>
    println(s"→ ${describeEvent(event)}")
  }
  println()

  println("3. РАБОТА С КАЛЕНДАРЕМ")
  println("-" * 60)

  val calendar1 = Calendar.withDefaultGroups
  println(s"✓ Создан календарь с ${calendar1.items.length} группами")

  val calendar2 = calendar1.addEvent(lecture)
  println(s"✓ Добавлено событие, теперь событий: ${calendar2.allEvents.length}")

  val calendar3 = calendar2
    .addEvent(meeting)
    .addEvent(reminder)
  println(s"✓ Добавлено еще 2 события, всего: ${calendar3.allEvents.length}")
  println()

  println("4. ПРОВЕРКА КОНФЛИКТОВ")
  println("-" * 60)

  // Строгая стратегия
  val strictCal = calendar3.withConflictStrategy(ConflictStrategies.strict)
  val conflicts1 = strictCal.findConflicts(lecture)
  println(s"✓ Строгая стратегия: найдено ${conflicts1.length} конфликтов для лекции")

  // Мягкая стратегия
  val softCal = calendar3.withConflictStrategy(ConflictStrategies.soft)
  val conflicts2 = softCal.findConflicts(lecture)
  println(s"✓ Мягкая стратегия: найдено ${conflicts2.length} конфликтов для лекции")

  // Кастомная стратегия
  val customStrategy: ConflictStrategy = (e1, e2) =>
    val buffer = 30 // 30 минут буфер
    val start1 = e1.startTime.minusMinutes(buffer)
    val end1 = e1.endTime.plusMinutes(buffer)
    val start2 = e2.startTime.minusMinutes(buffer)
    val end2 = e2.endTime.plusMinutes(buffer)
    start1.isBefore(end2) && start2.isBefore(end1)

  val customCal = calendar3.withConflictStrategy(customStrategy)
  val conflicts3 = customCal.findConflicts(lecture)
  println(s"✓ Кастомная стратегия (30 мин): найдено ${conflicts3.length} конфликтов")
  println()

  println("5. УВЕДОМЛЕНИЯ И ПОВТОРЯЮЩИЕСЯ СОБЫТИЯ")
  println("-" * 60)

  val lectureWithNotification = EventWithNotification(
    lecture,
    notificationType = "email",
    minutesBefore = 30
  )
  println(s"✓ Добавлено уведомление: ${lectureWithNotification.notificationType} за ${lectureWithNotification.minutesBefore} мин")

  val recurringLecture = RecurringEvent(
    lecture,
    intervalDays = 7,
    endDate = LocalDate.now().plusWeeks(8)
  )
  val occurrences = recurringLecture.generateOccurrences
  println(s"✓ Создано повторяющееся событие: ${occurrences.length} повторений")
  println()

  println("6. ФОРМАТИРОВАНИЕ СОБЫТИЙ")
  println("-" * 60)

  given EventFormatter[String] = EventFormatter.given_EventFormatter_String
  println(EventFormatter.format(lecture))
  println()

  println("7. СИСТЕМА УВЕДОМЛЕНИЙ")
  println("-" * 60)

  val consoleHandler: NotificationHandler = (event, msg) =>
    println(s"[CONSOLE] Уведомление для '${event.title}'")

  val emailHandler: NotificationHandler = (event, msg) =>
    println(s"[EMAIL] Отправка письма о '${event.title}'")

  val combinedHandler = NotificationService.combine(consoleHandler, emailHandler)

  val upcomingEvents = NotificationService.checkUpcoming(
    calendar3.allEvents,
    withinHours = 3
  )

  println(s"✓ Найдено ${upcomingEvents.length} предстоящих событий")
  upcomingEvents.headOption.foreach { case (event, _) =>
    println("✓ Отправка уведомлений через комбинированный обработчик:")
    combinedHandler(event, "Тестовое сообщение")
  }
  println()

  println("8. ГРУППИРОВКА СОБЫТИЙ")
  println("-" * 60)

  val group = CalendarItem.group(
    "Учебная неделя",
    CalendarItem.single(lecture),
    CalendarItem.single(meeting),
    CalendarItem.group(
      "Важные напоминания",
      CalendarItem.single(reminder)
    )
  )

  println("Структура календаря:")
  group.display()
  println(s"✓ Всего событий в группе: ${group.events.length}")
  println()

  println("9. СОХРАНЕНИЕ В JSON")
  println("-" * 60)

  val events = List(lecture, meeting, reminder)
  val json = Serialization.eventsToJson(events)
  println("✓ Сериализация в JSON:")
  println(json.take(200) + "...")
  println()

  val parsed = Serialization.eventsFromJson(json)
  parsed match
    case Right(loadedEvents) =>
      println(s"✓ Десериализация успешна: загружено ${loadedEvents.length} событий")
    case Left(error) =>
      println(s"✗ Ошибка десериализации: $error")
  println()

  println("10. РАБОТА С ФАЙЛАМИ")
  println("-" * 60)

  Storage.saveEvents(events, "demo_calendar.json") match
    case Right(_) =>
      println("✓ События сохранены в demo_calendar.json")
    case Left(error) =>
      println(s"✗ Ошибка сохранения: $error")

  Storage.loadEvents("demo_calendar.json") match
    case Right(loaded) =>
      println(s"✓ События загружены: ${loaded.length} событий")
    case Left(error) =>
      println(s"✗ Ошибка загрузки: $error")

  println()
  println("=" * 60)
  println("ДЕМОНСТРАЦИЯ ЗАВЕРШЕНА")
  println("=" * 60)
