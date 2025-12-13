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

case class InputState(stream: LazyList[String]):
  def readLine: (String, InputState) =
    (stream.head, InputState(stream.tail))

  def readInt: (Either[String, Int], InputState) =
    val (line, nextState) = readLine
    val result = try Right(line.toInt)
                 catch case _: NumberFormatException => Left(s"'$line' не число")
    (result, nextState)

  def readValidInt(min: Int, max: Int): IO[(Int, InputState)] =
    stream
      .map(line => try Right(line.toInt) catch case _: NumberFormatException => Left("Не число"))
      .map {
        case Right(n) if n >= min && n <= max => Some((n, InputState(stream.tail)))
        case Right(n) => IO.printLine(s"От $min до $max, пожалуйста").run(); None
        case Left(err) => IO.printLine(err).run(); None
      }
      .collectFirst { case Some(result) => result }
      .map(IO.pure)
      .getOrElse(readValidInt(min, max))

  def readDateTime(formatter: DateTimeFormatter): IO[(LocalDateTime, InputState)] =
    stream
      .map { line =>
        try Right(LocalDateTime.parse(line, formatter))
        catch case _: DateTimeParseException => Left("Формат: dd.MM.yyyy HH:mm")
      }
      .map {
        case Right(dt) => Some((dt, InputState(stream.tail)))
        case Left(err) => IO.printLine(err).run(); None
      }
      .collectFirst { case Some(result) => result }
      .map(IO.pure)
      .getOrElse(readDateTime(formatter))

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

  private def printWelcome: IO[Unit] =
    IO.pure(LocalDateTime.now())
      .flatMap(now => IO.printLine("Добро пожаловать в Ежедневник студента!")
        .flatMap(_ => IO.printLine(s"Текущее время: ${now.format(dateFormatter)}"))
        .flatMap(_ => IO.printLine("")))

  private def loadInitialCalendar: IO[Calendar] =
    IO.pure(Storage.autoLoad().foldLeft(Calendar.withDefaultGroups)((cal, event) => cal.addEvent(event)))

  private def checkInitialNotifications(calendar: Calendar): IO[Unit] =
    IO.pure(NotificationService.displayNotifications(calendar.allEvents))

  // Главный функциональный цикл
  private def mainLoop(calendar: Calendar, inputState: InputState): IO[Unit] =
    mainMenu.show.flatMap { menuText =>
      IO.printLine(menuText)
        .flatMap(_ => IO.print("Выберите действие: "))
        .flatMap(_ => inputState.readValidInt(0, mainMenu.items.length))
        .flatMap { case (choice, nextState) =>
          processChoice(choice, calendar).flatMap {
            case Some(newCalendar) => mainLoop(newCalendar, nextState)
            case None => IO.pure {
              Storage.autoSave(calendar.allEvents)
              println("До свидания! Спасибо за использование Ежедневника студента!")
            }
          }
        }
    }

  private def processChoice(choice: Int, calendar: Calendar): IO[Option[Calendar]] =
    if choice == 0 then IO.pure(None)
    else if choice > 0 && choice <= mainMenu.items.length then mainMenu.items(choice - 1).action(calendar)
    else IO.printLine("Неверный выбор.").flatMap(_ => pause).map(_ => Some(calendar))

  // Меню добавления события
  private def addEventMenu(calendar: Calendar): IO[Option[Calendar]] =
    val eventMenu = Menu("ДОБАВЛЕНИЕ СОБЫТИЯ", List(
      MenuItem("Учебное занятие", _ => createClassEventIO(calendar)),
      MenuItem("Встреча", _ => createMeetingEventIO(calendar)),
      MenuItem("Напоминание", _ => createReminderEventIO(calendar))
    ))
    val inputState = InputState(LazyList.continually(StdIn.readLine()))

    eventMenu.show
      .flatMap(IO.printLine)
      .flatMap(_ => IO.print("Выберите тип события: "))
      .flatMap(_ => inputState.readValidInt(0, 3))
      .flatMap { case (choice, _) =>
        choice match
          case 1 => createClassEventIO(calendar)
          case 2 => createMeetingEventIO(calendar)
          case 3 => createReminderEventIO(calendar)
          case 0 => IO.pure(Some(calendar))
          case _ => IO.printLine("Неверный выбор.").flatMap(_ => pause).map(_ => Some(calendar))
      }

  private def createClassEventIO(calendar: Calendar): IO[Option[Calendar]] =
    val inputState = InputState(LazyList.continually(StdIn.readLine()))
    for {
      title <- prompt("Название занятия: ")
      _ <- IO.print("Дата и время начала (dd.MM.yyyy HH:mm): ")
      startResult <- inputState.readDateTime(dateFormatter)
      startTime = startResult._1
      state1 = startResult._2
      _ <- IO.print("Дата и время окончания (dd.MM.yyyy HH:mm): ")
      endResult <- state1.readDateTime(dateFormatter)
      endTime = endResult._1
      location <- prompt("Место проведения: ")
      description <- prompt("Описание: ")
      subject <- prompt("Предмет: ")
      teacher <- prompt("Преподаватель: ")
      event = Event.createClass(title, startTime, endTime, location, description, subject, teacher)
      _ <- IO.printLine("Событие успешно добавлено!")
      _ <- pause
    } yield Some(handleConflicts(calendar, event))

  private def createMeetingEventIO(calendar: Calendar): IO[Option[Calendar]] =
    val inputState = InputState(LazyList.continually(StdIn.readLine()))
    for {
      title <- prompt("Название встречи: ")
      _ <- IO.print("Дата и время начала (dd.MM.yyyy HH:mm): ")
      startResult <- inputState.readDateTime(dateFormatter)
      startTime = startResult._1
      state1 = startResult._2
      _ <- IO.print("Дата и время окончания (dd.MM.yyyy HH:mm): ")
      endResult <- state1.readDateTime(dateFormatter)
      endTime = endResult._1
      location <- prompt("Место проведения: ")
      description <- prompt("Описание: ")
      participantsStr <- prompt("Введите участников через запятую: ")
      participants = participantsStr.split(",").map(_.trim).toList
      event = Event.createMeeting(title, startTime, endTime, location, description, participants)
      _ <- IO.printLine("Событие успешно добавлено!")
      _ <- pause
    } yield Some(handleConflicts(calendar, event))

  private def createReminderEventIO(calendar: Calendar): IO[Option[Calendar]] =
    val inputState = InputState(LazyList.continually(StdIn.readLine()))
    for {
      title <- prompt("Название напоминания: ")
      _ <- IO.print("Дата и время напоминания (dd.MM.yyyy HH:mm): ")
      startResult <- inputState.readDateTime(dateFormatter)
      startTime = startResult._1
      endTime = startTime.plusMinutes(30)
      description <- prompt("Описание: ")
      minutesStr <- prompt("За сколько минут напомнить (по умолчанию 15): ")
      reminderMinutes = if minutesStr.isEmpty then 15 else minutesStr.toIntOption.getOrElse(15)
      event = Event.createReminder(title, startTime, endTime, "", description, reminderMinutes)
      _ <- IO.printLine("Событие успешно добавлено!")
      _ <- pause
    } yield Some(handleConflicts(calendar, event))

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

  private def viewCalendarMenu(calendar: Calendar): IO[Option[Calendar]] =
    val viewMenu = Menu("ПРОСМОТР КАЛЕНДАРЯ", List(
      MenuItem("Простой вид", cal => IO.pure(cal.display()).flatMap(_ => pause).map(_ => Some(cal))),
      MenuItem("Детальный вид", cal => {
        given EventFormatter[String] = EventFormatter.given_EventFormatter_String
        IO.pure(cal.displayDetailed()).flatMap(_ => pause).map(_ => Some(cal))
      })
    ))
    val inputState = InputState(LazyList.continually(StdIn.readLine()))

    viewMenu.show
      .flatMap(IO.printLine)
      .flatMap(_ => IO.print("Выберите вид: "))
      .flatMap(_ => inputState.readValidInt(0, 2))
      .flatMap { case (choice, _) =>
        choice match
          case 1 => IO.pure(calendar.display()).flatMap(_ => pause).map(_ => Some(calendar))
          case 2 =>
            given EventFormatter[String] = EventFormatter.given_EventFormatter_String
            IO.pure(calendar.displayDetailed()).flatMap(_ => pause).map(_ => Some(calendar))
          case 0 => IO.pure(Some(calendar))
          case _ => IO.printLine("Неверный выбор.").flatMap(_ => pause).map(_ => Some(calendar))
      }

  private def checkNotifications(calendar: Calendar): IO[Option[Calendar]] =
    IO.pure(NotificationService.displayNotifications(calendar.allEvents))
      .flatMap(_ => pause)
      .map(_ => Some(calendar))

  private def settingsMenu(calendar: Calendar): IO[Option[Calendar]] =
    val settingsMenu = Menu("НАСТРОЙКИ", List(
      MenuItem("Стратегия проверки конфликтов", changeConflictStrategy),
      MenuItem("Стратегия временных интервалов", changeTimeIntervalStrategy)
    ))
    val inputState = InputState(LazyList.continually(StdIn.readLine()))

    settingsMenu.show
      .flatMap(IO.printLine)
      .flatMap(_ => IO.print("Выберите настройку: "))
      .flatMap(_ => inputState.readValidInt(0, 2))
      .flatMap { case (choice, _) =>
        choice match
          case 1 => changeConflictStrategy(calendar)
          case 2 => changeTimeIntervalStrategy(calendar)
          case 0 => IO.pure(Some(calendar))
          case _ => IO.printLine("Неверный выбор.").flatMap(_ => pause).map(_ => Some(calendar))
      }

  private def changeConflictStrategy(calendar: Calendar): IO[Option[Calendar]] =
    val inputState = InputState(LazyList.continually(StdIn.readLine()))

    IO.printLine("\n=== СТРАТЕГИЯ КОНФЛИКТОВ ===\n1. Строгая (точное пересечение)\n2. Мягкая (с 15-минутным буфером)\n0. Назад")
      .flatMap(_ => IO.print("Ваш выбор: "))
      .flatMap(_ => inputState.readValidInt(0, 2))
      .flatMap { case (choice, _) =>
        choice match
          case 1 => IO.printLine("Установлена строгая стратегия.")
            .map(_ => Some(calendar.withConflictStrategy(ConflictStrategies.strict)))
          case 2 => IO.printLine("Установлена мягкая стратегия.")
            .map(_ => Some(calendar.withConflictStrategy(ConflictStrategies.soft)))
          case 0 => IO.pure(Some(calendar))
          case _ => IO.printLine("Неверный выбор.").map(_ => Some(calendar))
      }

  private def changeTimeIntervalStrategy(calendar: Calendar): IO[Option[Calendar]] =
    val inputState = InputState(LazyList.continually(StdIn.readLine()))

    IO.printLine("\n=== ВРЕМЕННЫЕ ИНТЕРВАЛЫ ===\n1. Фиксированный интервал\n2. Динамический интервал\n0. Назад")
      .flatMap(_ => IO.print("Ваш выбор: "))
      .flatMap(_ => inputState.readValidInt(0, 2))
      .flatMap { case (choice, _) =>
        choice match
          case 1 => IO.printLine("Установлена стратегия фиксированного интервала.")
            .map(_ => Some(calendar.withTimeIntervalStrategy(TimeIntervalStrategies.fixed)))
          case 2 => IO.printLine("Установлена стратегия динамического интервала.")
            .map(_ => Some(calendar.withTimeIntervalStrategy(TimeIntervalStrategies.dynamic(1.2))))
          case 0 => IO.pure(Some(calendar))
          case _ => IO.printLine("Неверный выбор.").map(_ => Some(calendar))
      }

  private def addDemoEventsAction(calendar: Calendar): IO[Option[Calendar]] =
    IO.printLine("\nДОБАВЛЕНИЕ ДЕМО-СОБЫТИЙ")
      .flatMap(_ => IO.printLine("-" * 30))
      .flatMap(_ => IO.pure(addDemoEvents(calendar)))
      .flatMap { newCalendar =>
        IO.printLine("Демонстрационные события добавлены.")
          .flatMap(_ => pause)
          .map(_ => Some(newCalendar))
      }

  private def addDemoEvents(calendar: Calendar): Calendar = {
    val now = LocalDateTime.now()

    val lecture = Event.createClass(
      "Как не уснуть на парах",
      now.plusHours(2),
      now.plusHours(4),
      "Аудитория 404 (не найдена)",
      "Лекция о том, почему LazyList лениво вычисляется, а студенты нет",
      "Функциональное программирование и кофеин",
      "Профессор Монад"
    )

    val meeting = Event.createMeeting(
      "Срочное совещание о переносе дедлайна",
      now.plusHours(1),
      now.plusHours(2),
      "Кабинет декана (если найдёте)",
      "Обсуждаем, как убедить препода что 'компилятор съел мою домашку'",
      List("Староста", "Ответственный за оправдания", "Тот кто точно не сделал")
    )

    val reminder = Event.createReminder(
      "Паника перед дедлайном",
      now.plusDays(1).withHour(3).withMinute(0),
      now.plusDays(1).withHour(3).withMinute(30),
      "",
      "Начать делать то, что задали месяц назад. Кофе припасён, stackoverflow открыт, IDE запущена.",
      60
    )

    val exam = Event.createClass(
      "Экзамен по квантовой механике случайных багов",
      now.plusDays(7).withHour(9).withMinute(0),
      now.plusDays(7).withHour(12).withMinute(0),
      "Главный корпус, там где wifi не ловит",
      "Принести: ручку, мозг (опционально), удачу (обязательно)",
      "Теория относительности дедлайнов",
      "Доктор Баг Фиксер"
    )

    calendar
      .addEvent(lecture)
      .addEvent(meeting)
      .addEvent(reminder)
      .addEvent(exam)
  }

  private def saveDataAction(calendar: Calendar): IO[Option[Calendar]] =
    IO.pure(Storage.autoSave(calendar.allEvents))
      .flatMap(_ => pause)
      .map(_ => Some(calendar))

  private def prompt(message: String): IO[String] =
    IO.print(message).flatMap(_ => IO.readLine())

  private def pause: IO[Unit] =
    IO.printLine("\nНажмите Enter для продолжения...").flatMap(_ => IO.readLine()).map(_ => ())