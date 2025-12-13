package studentplanner.console

import studentplanner.domain.*
import studentplanner.services.*
import studentplanner.io.*
import scala.io.StdIn
import java.time.LocalDateTime
import java.time.format.{DateTimeFormatter, DateTimeParseException}

// Декларативная структура меню
case class MenuItem(text: String, action: Calendar => Option[Calendar])

case class Menu(title: String, items: List[MenuItem]):
  def show: String =
    val header = s"\n${"=" * 50}\n$title\n${"=" * 50}"
    val itemsList = items.zipWithIndex.map { case (item, idx) =>
      s"${idx + 1}. ${item.text}"
    }.mkString("\n")
    val footer = s"0. ${if title == "ГЛАВНОЕ МЕНЮ" then "Выход" else "Назад"}\n${"=" * 50}"
    s"$header\n$itemsList\n$footer"

  def execute(choice: Int, calendar: Calendar): Option[Calendar] =
    if choice == 0 then None
    else if choice > 0 && choice <= items.length then
      items(choice - 1).action(calendar)
    else
      println("Неверный выбор.")
      Some(calendar)

// Типы для подменю
enum EventType:
  case Class, Meeting, Reminder

enum ViewMode:
  case Simple, Detailed

enum ConflictStrategyChoice:
  case Strict, Soft

enum TimeIntervalChoice:
  case Fixed, Dynamic

// Консольный интерфейс
object ConsoleUI:
  import EventType.*, ViewMode.*, ConflictStrategyChoice.*, TimeIntervalChoice.*

  private val dateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")

  // Ленивый поток ввода с консоли
  private def consoleInputStream: LazyList[String] =
    LazyList.continually(StdIn.readLine())

  // Главное меню (декларативное описание)
  private lazy val mainMenu: Menu = Menu("ГЛАВНОЕ МЕНЮ", List(
    MenuItem("Добавить событие", cal => Some(addEventMenu(cal))),
    MenuItem("Просмотреть календарь", cal => {
      viewCalendarMenu(cal)
      pause()
      Some(cal)
    }),
    MenuItem("Проверить уведомления", cal => {
      NotificationService.displayNotifications(cal.allEvents)
      pause()
      Some(cal)
    }),
    MenuItem("Настройки", cal => Some(settingsMenu(cal))),
    MenuItem("Добавить демо-события", cal => {
      val newCal = addDemoEvents(cal)
      Storage.autoSave(newCal.allEvents)
      Some(newCal)
    }),
    MenuItem("Сохранить данные", cal => {
      Storage.autoSave(cal.allEvents)
      pause()
      Some(cal)
    })
  ))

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

    // Основной цикл с использованием LazyList
    def menuLoop(cal: Calendar): Unit =
      println(mainMenu.show)
      print("Выберите действие: ")

      mainMenu.execute(readInt(), cal) match
        case Some(newCal) => menuLoop(newCal)
        case None =>
          Storage.autoSave(cal.allEvents)
          println("До свидания! Спасибо за использование Ежедневника студента!")

    menuLoop(calendar)

  // Меню добавления события
  private def addEventMenu(calendar: Calendar): Calendar =
    val addEvent = (eventCreator: () => Event) => (cal: Calendar) =>
      val event = eventCreator()
      val conflictHandler: List[Event] => Unit = conflicts =>
        println(s"\nПредупреждение: обнаружено конфликтов: ${conflicts.length}")
        conflicts.foreach { c =>
          println(s"  - ${c.title} (${c.startTime.format(dateFormatter)})")
        }
        println()

      val newCal = cal.addEvent(event, conflictHandler)
      Storage.autoSave(newCal.allEvents)
      println("Событие успешно добавлено!")
      Some(newCal)

    val eventMenu = Menu("ДОБАВЛЕНИЕ СОБЫТИЯ", List(
      MenuItem("Учебное занятие", addEvent(() => createClassEvent())),
      MenuItem("Встреча", addEvent(() => createMeetingEvent())),
      MenuItem("Напоминание", addEvent(() => createReminderEvent()))
    ))

    println(eventMenu.show)
    print("Выберите тип события: ")

    eventMenu.execute(readInt(), calendar).getOrElse(calendar)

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
    val viewMenu = Menu("ПРОСМОТР КАЛЕНДАРЯ", List(
      MenuItem("Простой вид", cal => {
        cal.display()
        Some(cal)
      }),
      MenuItem("Детальный вид", cal => {
        given EventFormatter[String] = EventFormatter.given_EventFormatter_String
        cal.displayDetailed()
        Some(cal)
      })
    ))

    println(viewMenu.show)
    print("Выберите вид: ")

    viewMenu.execute(readInt(), calendar)

  private def settingsMenu(calendar: Calendar): Calendar =
    val settingsMenu = Menu("НАСТРОЙКИ", List(
      MenuItem("Стратегия проверки конфликтов", changeConflictStrategy),
      MenuItem("Стратегия временных интервалов", changeTimeIntervalStrategy)
    ))

    println(settingsMenu.show)
    print("Выберите настройку: ")

    settingsMenu.execute(readInt(), calendar).getOrElse(calendar)

  private def changeConflictStrategy(calendar: Calendar): Option[Calendar] =
    val strategyMenu = Menu("СТРАТЕГИЯ КОНФЛИКТОВ", List(
      MenuItem("Строгая (точное пересечение)", cal => {
        println("Установлена строгая стратегия проверки конфликтов.")
        Some(cal.withConflictStrategy(ConflictStrategies.strict))
      }),
      MenuItem("Мягкая (с 15-минутным буфером)", cal => {
        println("Установлена мягкая стратегия проверки конфликтов.")
        Some(cal.withConflictStrategy(ConflictStrategies.soft))
      })
    ))

    println(strategyMenu.show)
    print("Ваш выбор: ")

    strategyMenu.execute(readInt(), calendar)

  private def changeTimeIntervalStrategy(calendar: Calendar): Option[Calendar] =
    val intervalMenu = Menu("ВРЕМЕННЫЕ ИНТЕРВАЛЫ", List(
      MenuItem("Фиксированный интервал", cal => {
        println("Установлена стратегия фиксированного интервала.")
        Some(cal.withTimeIntervalStrategy(TimeIntervalStrategies.fixed))
      }),
      MenuItem("Динамический интервал", cal => {
        println("Установлена стратегия динамического интервала.")
        Some(cal.withTimeIntervalStrategy(TimeIntervalStrategies.dynamic(1.2)))
      })
    ))

    println(intervalMenu.show)
    print("Ваш выбор: ")

    intervalMenu.execute(readInt(), calendar)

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
