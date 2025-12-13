package studentplanner.io

import studentplanner.domain.Event
import scala.io.Source
import scala.util.{Try, Using}
import java.nio.file.{Files, Paths, StandardOpenOption}

// Работа с файлами
object Storage:
  private val defaultFilePath = "student_calendar.json"

  // Обертка для логирования с замером времени
  private def withLogging[A](operationName: String)(operation: => A): A =
    println(s"[Начало] $operationName...")
    val startTime = System.currentTimeMillis()
    try
      val result = operation
      val duration = System.currentTimeMillis() - startTime
      println(s"[Успех] $operationName завершено за ${duration}ms")
      result
    catch
      case e: Exception =>
        val duration = System.currentTimeMillis() - startTime
        println(s"[Ошибка] $operationName провалено за ${duration}ms: ${e.getMessage}")
        throw e

  // Вспомогательная функция для условного выполнения
  private def executeIf[A](condition: Boolean)(operation: => A)(default: => A): A =
    if condition then operation else default

  def loadEvents(filePath: String = defaultFilePath): Either[String, List[Event]] =

    val fileReadResult = Try {
      Using(Source.fromFile(filePath))(_.mkString).get
    }.toEither

    // Проверка реза 
    if fileReadResult.isLeft then
      return Left(s"Не удалось прочитать файл: ${fileReadResult.left.getOrElse(new Exception("Unknown error")).getMessage}")
    
    val jsonContent = fileReadResult.getOrElse("")

    
    val parseResult = Serialization.eventsFromJson(jsonContent)


    if parseResult.isLeft then
      val error = parseResult.left.getOrElse(new Exception("Unknown error"))
      return Left(s"Ошибка парсинга JSON: ${error.getMessage}")

    Right(parseResult.getOrElse(List.empty))

  def saveEvents(events: List[Event], filePath: String = defaultFilePath): Either[String, Unit] =
    Try {
      val json = Serialization.eventsToJson(events)
      val path = Paths.get(filePath)
      Files.writeString(path, json, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)
      ()
    }.toEither.left.map(e => s"Не удалось сохранить файл: ${e.getMessage}")

  def saveEventsAsCsv(events: List[Event], filePath: String = "student_calendar.csv"): Either[String, Unit] =
    Try {
      val csv = Serialization.eventsToCsv(events)
      val path = Paths.get(filePath)
      Files.writeString(path, csv, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)
      ()
    }.toEither.left.map(e => s"Не удалось сохранить CSV: ${e.getMessage}")

  def fileExists(filePath: String = defaultFilePath): Boolean =
    Files.exists(Paths.get(filePath))

  def autoSave(events: List[Event], filePath: String = defaultFilePath): Unit =
    saveEvents(events, filePath) match
      case Right(_) =>
        println(s"Данные успешно сохранены в $filePath")
      case Left(error) =>
        println(s"Ошибка при сохранении: $error")

  def autoLoad(filePath: String = defaultFilePath): List[Event] =
    if !fileExists(filePath) then
      println(s"Файл $filePath не найден, начинаем с пустого календаря")
      List.empty
    else
      loadEvents(filePath) match
        case Right(events) =>
          println(s"Загружено ${events.length} событий из $filePath")
          events
        case Left(error) =>
          println(s"Ошибка при загрузке: $error")
          List.empty

  // С логированием времени выполнения
  def autoLoadWithLogging(filePath: String = defaultFilePath): List[Event] =
    withLogging("Загрузка событий") {
      autoLoad(filePath)
    }

  // Загружает только если файл существует
  def loadIfExists(filePath: String = defaultFilePath): List[Event] =
    executeIf(fileExists(filePath)) {
      loadEvents(filePath).getOrElse(List.empty)
    } {
      println(s"Файл $filePath не найден")
      List.empty
    }
