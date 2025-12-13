package studentplanner.console

import studentplanner.domain.*
import studentplanner.io.*
import studentplanner.services.*

import java.time.LocalDateTime
import java.time.format.{DateTimeFormatter, DateTimeParseException}
import scala.annotation.tailrec
import scala.io.StdIn

// Простая монада для чистого ввода/вывода
case class IO[A](run: () => A):
  def map[B](f: A => B): IO[B] = IO(() => f(run()))
  def flatMap[B](f: A => IO[B]): IO[B] = IO(() => f(run()).run())

object IO:
  def pure[A](a: A): IO[A] = IO(() => a)
  def readLine(prompt: String = ""): IO[String] =
    IO(() => { if prompt.nonEmpty then print(prompt); StdIn.readLine() })
  def printLine(msg: String): IO[Unit] = IO(() => println(msg))
  def print(msg: String): IO[Unit] = IO(() => Console.print(msg))
  def unit: IO[Unit] = pure(())

case class MenuItem(text: String, action: Calendar => IO[Option[Calendar]])

case class Menu(title: String, items: List[MenuItem]):
  def show: IO[String] = IO.pure {
    val header = s"\n${"=" * 50}\n$title\n${"=" * 50}"
    val itemsList = items.zipWithIndex.map { case (item, idx) =>
      s"${idx + 1}. ${item.text}"
    }.mkString("\n")
    val footer = s"0. ${if title == "ГЛАВНОЕ МЕНЮ" then "Выход" else "Назад"}\n${"=" * 50}"
    s"$header\n$itemsList\n$footer"
  }

// Функциональная обертка для чтения из LazyList
case class InputState(stream: LazyList[String], currentInput: String = ""):
  def readLine: (String, InputState) =
    val (head, tail) = (stream.head, stream.tail)
    (head, InputState(tail, head))

  def readInt: (Int, InputState) =
    val (line, nextState) = readLine
    val result = try line.toInt catch case _: Exception => -1
    (result, nextState)

object ConsoleUI:
  private val dateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")

  // Главное меню
  private lazy val mainMenu: Menu = Menu("ГЛАВНОЕ МЕНЮ", List(
    MenuItem("Добавить событие", addEventMenu),
    MenuItem("Просмотреть календарь", viewCalendarMenu),
    MenuItem("Проверить уведомления", checkNotifications),
    MenuItem("Настройки", settingsMenu),
    MenuItem("Добавить демо-события", addDemoEventsAction),
    MenuItem("Сохранить данные", saveDataAction)
  ))

  def run(): Unit = {
    val program = for {
      _ <- printWelcome
      calendar <- loadInitialCalendar
      _ <- checkInitialNotifications(calendar)
      _ <- mainLoop(calendar, InputState(LazyList.continually(StdIn.readLine())))
    } yield ()

    program.run()
  }

  private def printWelcome: IO[Unit] = for {
    now <- IO.pure(LocalDateTime.now())
    _ <- IO.printLine("Добро пожаловать в Ежедневник студента!")
    _ <- IO.printLine(s"Текущее время: ${now.format(dateFormatter)}")
    _ <- IO.printLine("")
  } yield ()

  private def loadInitialCalendar: IO[Calendar] = IO.pure {
    val savedEvents = Storage.autoLoad()
    savedEvents.foldLeft(Calendar.withDefaultGroups) { (cal, event) =>
      cal.addEvent(event)
    }
  }

  private def checkInitialNotifications(calendar: Calendar): IO[Unit] = IO.pure {
    NotificationService.displayNotifications(calendar.allEvents)
  }

  // Главный функциональный цикл
  private def mainLoop(calendar: Calendar, inputState: InputState): IO[Unit] = {
    for {
      menuText <- mainMenu.show
      _ <- IO.printLine(menuText)
      _ <- IO.print("Выберите действие: ")
      (choice, nextState) = inputState.readInt
      result <- processChoice(choice, calendar, nextState)
      _ <- result match {
        case Some(newCalendar) => mainLoop(newCalendar, nextState)
        case None =>
          IO.pure {
            Storage.autoSave(calendar.allEvents)
            println("До свидания! Спасибо за использование Ежедневника студента!")
          }
      }
    } yield ()
  }

  private def processChoice(choice: Int, calendar: Calendar, inputState: InputState): IO[Option[Calendar]] = choice match {
    case 0 => IO.pure(None)
    case n if n > 0 && n <= mainMenu.items.length =>
      mainMenu.items(n - 1).action(calendar)
    case _ =>
      for {
        _ <- IO.printLine("Неверный выбор.")
        _ <- pause
      } yield Some(calendar)
  }

  // Меню добавления события
  private def addEventMenu(calendar: Calendar): IO[Option[Calendar]] = {
    val eventMenu = Menu("ДОБАВЛЕНИЕ СОБЫТИЯ", List(
      MenuItem("Учебное занятие", _ => createClassEventIO(calendar)),
      MenuItem("Встреча", _ => createMeetingEventIO(calendar)),
      MenuItem("Напоминание", _ => createReminderEventIO(calendar))
    ))

    for {
      menuText <- eventMenu.show
      _ <- IO.printLine(menuText)
      _ <- IO.print("Выберите тип события: ")
      choice <- IO.readLine().map(_.toIntOption.getOrElse(-1))
      result <- choice match {
        case 1 => createClassEventIO(calendar)
        case 2 => createMeetingEventIO(calendar)
        case 3 => createReminderEventIO(calendar)
        case _ =>
          for {
            _ <- IO.printLine("Неверный выбор.")
            _ <- pause
          } yield Some(calendar)
      }
    } yield result
  }

  private def createClassEventIO(calendar: Calendar): IO[Option[Calendar]] = for {
    title <- prompt("Название занятия: ")
    startTime <- promptDateTime("Дата и время начала (dd.MM.yyyy HH:mm): ")
    endTime <- promptDateTime("Дата и время окончания (dd.MM.yyyy HH:mm): ")
    location <- prompt("Место проведения: ")
    description <- prompt("Описание: ")
    subject <- prompt("Предмет: ")
    teacher <- prompt("Преподаватель: ")

    event = Event.createClass(title, startTime, endTime, location, description, subject, teacher)
    newCalendar = handleConflicts(calendar, event)
    _ <- IO.printLine("Событие успешно добавлено!")
    _ <- pause
  } yield Some(newCalendar)

  private def createMeetingEventIO(calendar: Calendar): IO[Option[Calendar]] = for {
    title <- prompt("Название встречи: ")
    startTime <- promptDateTime("Дата и время начала (dd.MM.yyyy HH:mm): ")
    endTime <- promptDateTime("Дата и время окончания (dd.MM.yyyy HH:mm): ")
    location <- prompt("Место проведения: ")
    description <- prompt("Описание: ")
    participantsStr <- prompt("Введите участников через запятую: ")

    participants = participantsStr.split(",").map(_.trim).toList
    event = Event.createMeeting(title, startTime, endTime, location, description, participants)
    newCalendar = handleConflicts(calendar, event)
    _ <- IO.printLine("Событие успешно добавлено!")
    _ <- pause
  } yield Some(newCalendar)

  private def createReminderEventIO(calendar: Calendar): IO[Option[Calendar]] = for {
    title <- prompt("Название напоминания: ")
    startTime <- promptDateTime("Дата и время напоминания (dd.MM.yyyy HH:mm): ")
    endTime = startTime.plusMinutes(30)
    description <- prompt("Описание: ")
    minutesStr <- prompt("За сколько минут напомнить (по умолчанию 15): ")

    reminderMinutes = if minutesStr.isEmpty then 15 else minutesStr.toIntOption.getOrElse(15)
    event = Event.createReminder(title, startTime, endTime, "", description, reminderMinutes)
    newCalendar = handleConflicts(calendar, event)
    _ <- IO.printLine("Событие успешно добавлено!")
    _ <- pause
  } yield Some(newCalendar)

  private def handleConflicts(calendar: Calendar, event: Event): Calendar = {
    val conflicts = calendar.findConflicts(event)
    if conflicts.nonEmpty then {
      println(s"\nПредупреждение: обнаружено конфликтов: ${conflicts.length}")
      conflicts.foreach { c =>
        println(s"  - ${c.title} (${c.startTime.format(dateFormatter)})")
      }
      println()
    }
    calendar.addEvent(event, _ => ())
  }

  private def viewCalendarMenu(calendar: Calendar): IO[Option[Calendar]] = {
    val viewMenu = Menu("ПРОСМОТР КАЛЕНДАРЯ", List(
      MenuItem("Простой вид", cal => {
        cal.display()
        pause.map(_ => Some(cal))
      }),
      MenuItem("Детальный вид", cal => {
        given EventFormatter[String] = EventFormatter.given_EventFormatter_String
        cal.displayDetailed()
        pause.map(_ => Some(cal))
      })
    ))

    for {
      menuText <- viewMenu.show
      _ <- IO.printLine(menuText)
      _ <- IO.print("Выберите вид: ")
      choice <- IO.readLine().map(_.toIntOption.getOrElse(-1))
      result <- choice match {
        case 1 =>
          calendar.display()
          pause.map(_ => Some(calendar))
        case 2 =>
          given EventFormatter[String] = EventFormatter.given_EventFormatter_String
          calendar.displayDetailed()
          pause.map(_ => Some(calendar))
        case _ =>
          for {
            _ <- IO.printLine("Неверный выбор.")
            _ <- pause
          } yield Some(calendar)
      }
    } yield result
  }

  private def checkNotifications(calendar: Calendar): IO[Option[Calendar]] =
    for {
      _ <- IO.pure(NotificationService.displayNotifications(calendar.allEvents))
      _ <- pause
    } yield Some(calendar)

  private def settingsMenu(calendar: Calendar): IO[Option[Calendar]] = {
    val settingsMenu = Menu("НАСТРОЙКИ", List(
      MenuItem("Стратегия проверки конфликтов", changeConflictStrategy),
      MenuItem("Стратегия временных интервалов", changeTimeIntervalStrategy)
    ))

    for {
      menuText <- settingsMenu.show
      _ <- IO.printLine(menuText)
      _ <- IO.print("Выберите настройку: ")
      choice <- IO.readLine().map(_.toIntOption.getOrElse(-1))
      result <- choice match {
        case 1 => changeConflictStrategy(calendar)
        case 2 => changeTimeIntervalStrategy(calendar)
        case _ =>
          for {
            _ <- IO.printLine("Неверный выбор.")
            _ <- pause
          } yield Some(calendar)
      }
    } yield result
  }

  private def changeConflictStrategy(calendar: Calendar): IO[Option[Calendar]] = {
    val strategyMenu = Menu("СТРАТЕГИЯ КОНФЛИКТОВ", List(
      MenuItem("Строгая (точное пересечение)", cal => {
        IO.printLine("Установлена строгая стратегия проверки конфликтов.")
          .map(_ => Some(cal.withConflictStrategy(ConflictStrategies.strict)))
      }),
      MenuItem("Мягкая (с 15-минутным буфером)", cal => {
        IO.printLine("Установлена мягкая стратегия проверки конфликтов.")
          .map(_ => Some(cal.withConflictStrategy(ConflictStrategies.soft)))
      })
    ))

    for {
      menuText <- strategyMenu.show
      _ <- IO.printLine(menuText)
      _ <- IO.print("Ваш выбор: ")
      choice <- IO.readLine().map(_.toIntOption.getOrElse(-1))
      result <- choice match {
        case 1 =>
          IO.printLine("Установлена строгая стратегия проверки конфликтов.")
            .map(_ => Some(calendar.withConflictStrategy(ConflictStrategies.strict)))
        case 2 =>
          IO.printLine("Установлена мягкая стратегия проверки конфликтов.")
            .map(_ => Some(calendar.withConflictStrategy(ConflictStrategies.soft)))
        case _ =>
          for {
            _ <- IO.printLine("Неверный выбор.")
            _ <- pause
          } yield Some(calendar)
      }
    } yield result
  }

  private def changeTimeIntervalStrategy(calendar: Calendar): IO[Option[Calendar]] = {
    val intervalMenu = Menu("ВРЕМЕННЫЕ ИНТЕРВАЛЫ", List(
      MenuItem("Фиксированный интервал", cal => {
        IO.printLine("Установлена стратегия фиксированного интервала.")
          .map(_ => Some(cal.withTimeIntervalStrategy(TimeIntervalStrategies.fixed)))
      }),
      MenuItem("Динамический интервал", cal => {
        IO.printLine("Установлена стратегия динамического интервала.")
          .map(_ => Some(cal.withTimeIntervalStrategy(TimeIntervalStrategies.dynamic(1.2))))
      })
    ))

    for {
      menuText <- intervalMenu.show
      _ <- IO.printLine(menuText)
      _ <- IO.print("Ваш выбор: ")
      choice <- IO.readLine().map(_.toIntOption.getOrElse(-1))
      result <- choice match {
        case 1 =>
          IO.printLine("Установлена стратегия фиксированного интервала.")
            .map(_ => Some(calendar.withTimeIntervalStrategy(TimeIntervalStrategies.fixed)))
        case 2 =>
          IO.printLine("Установлена стратегия динамического интервала.")
            .map(_ => Some(calendar.withTimeIntervalStrategy(TimeIntervalStrategies.dynamic(1.2))))
        case _ =>
          for {
            _ <- IO.printLine("Неверный выбор.")
            _ <- pause
          } yield Some(calendar)
      }
    } yield result
  }

  private def addDemoEventsAction(calendar: Calendar): IO[Option[Calendar]] =
    for {
      _ <- IO.printLine("\nДОБАВЛЕНИЕ ДЕМО-СОБЫТИЙ")
      _ <- IO.printLine("-" * 30)
      newCalendar <- IO.pure(addDemoEvents(calendar))
      _ <- IO.printLine("Демонстрационные события добавлены.")
      _ <- pause
    } yield Some(newCalendar)

  private def addDemoEvents(calendar: Calendar): Calendar = {
    val now = LocalDateTime.now()

    val class1 = Event.createClass(
      "Лекция ",
      now.plusHours(2),
      now.plusHours(4),
      " 304",
      "Паттерны проектирования",
      "",
      ""
    )

    val meeting = Event.createMeeting(
      "Встреча проекта",
      now.plusHours(1),
      now.plusHours(2),
      " 405",
      "Обсуждение архитектуры",
      List("")
    )

    val reminder = Event.createReminder(
      "Сдать лабораторную работу",
      now.plusDays(1).withHour(18).withMinute(0),
      now.plusDays(1).withHour(18).withMinute(30),
      "",
      "Не забыть сдать работу по функциональному программированию",
      60
    )

    calendar
      .addEvent(class1)
      .addEvent(meeting)
      .addEvent(reminder)
  }

  private def saveDataAction(calendar: Calendar): IO[Option[Calendar]] =
    for {
      _ <- IO.pure(Storage.autoSave(calendar.allEvents))
      _ <- pause
    } yield Some(calendar)

  // Вспомогательные функции для чистого ввода
  private def prompt(message: String): IO[String] =
    IO.readLine(message + " ")

  private def promptDateTime(promptText: String): IO[LocalDateTime] =
    readDateTimeLoop(promptText).flatMap {
      case Some(dt) => IO.pure(dt)
      case None => promptDateTime(promptText) // рекурсия при ошибке
    }

  private def readDateTimeLoop(promptText: String): IO[Option[LocalDateTime]] =
    for {
      input <- prompt(promptText)
      result <- try {
        IO.pure(Some(LocalDateTime.parse(input, dateFormatter)))
      } catch {
        case _: DateTimeParseException =>
          for {
            _ <- IO.printLine("Неверный формат даты. Используйте dd.MM.yyyy HH:mm")
          } yield None
      }
    } yield result

  private def pause: IO[Unit] =
    for {
      _ <- IO.printLine("\nНажмите Enter для продолжения...")
      _ <- IO.readLine()
    } yield ()