package studentplanner.io

import studentplanner.domain.Event
import scala.io.Source
import scala.util.{Try, Using}
import java.nio.file.{Files, Paths, StandardOpenOption}

// Работа с файлами
object Storage:
  private val defaultFilePath = "student_calendar.json"

  def loadEvents(filePath: String = defaultFilePath): Either[String, List[Event]] =
    Try {
      Using(Source.fromFile(filePath))(_.mkString).get
    }.toEither
      .left.map(e => s"Не удалось прочитать файл: ${e.getMessage}")
      .flatMap { json =>
        Serialization.eventsFromJson(json)
          .left.map(e => s"Ошибка парсинга JSON: ${e.getMessage}")
      }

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
