package studentplanner.io

import studentplanner.domain.*
import io.circe.*
import io.circe.syntax.*
import io.circe.parser.*
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

// Сериализация в JSON/CSV
object Serialization:
  private val dateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME

  given Encoder[LocalDateTime] = Encoder.encodeString.contramap(_.format(dateTimeFormatter))

  given Decoder[LocalDateTime] = Decoder.decodeString.emap { str =>
    try Right(LocalDateTime.parse(str, dateTimeFormatter))
    catch case e: Exception => Left(s"Invalid datetime: $str")
  }

  // Encoder для Event (используя pattern matching)
  given Encoder[Event] = event => event match
    case Event.ClassEvent(title, start, end, loc, desc, subj, teacher) =>
      Json.obj(
        "type" -> "ClassEvent".asJson,
        "title" -> title.asJson,
        "startTime" -> start.asJson,
        "endTime" -> end.asJson,
        "location" -> loc.asJson,
        "description" -> desc.asJson,
        "subject" -> subj.asJson,
        "teacher" -> teacher.asJson
      )

    case Event.MeetingEvent(title, start, end, loc, desc, participants) =>
      Json.obj(
        "type" -> "MeetingEvent".asJson,
        "title" -> title.asJson,
        "startTime" -> start.asJson,
        "endTime" -> end.asJson,
        "location" -> loc.asJson,
        "description" -> desc.asJson,
        "participants" -> participants.asJson
      )

    case Event.ReminderEvent(title, start, end, loc, desc, reminderMin) =>
      Json.obj(
        "type" -> "ReminderEvent".asJson,
        "title" -> title.asJson,
        "startTime" -> start.asJson,
        "endTime" -> end.asJson,
        "location" -> loc.asJson,
        "description" -> desc.asJson,
        "reminderMinutes" -> reminderMin.asJson
      )

  // Decoder для Event
  given Decoder[Event] = (c: HCursor) =>
    c.downField("type").as[String].flatMap {
      case "ClassEvent" =>
        for
          title <- c.downField("title").as[String]
          start <- c.downField("startTime").as[LocalDateTime]
          end <- c.downField("endTime").as[LocalDateTime]
          loc <- c.downField("location").as[String]
          desc <- c.downField("description").as[String]
          subj <- c.downField("subject").as[String]
          teacher <- c.downField("teacher").as[String]
        yield Event.ClassEvent(title, start, end, loc, desc, subj, teacher)

      case "MeetingEvent" =>
        for
          title <- c.downField("title").as[String]
          start <- c.downField("startTime").as[LocalDateTime]
          end <- c.downField("endTime").as[LocalDateTime]
          loc <- c.downField("location").as[String]
          desc <- c.downField("description").as[String]
          participants <- c.downField("participants").as[List[String]]
        yield Event.MeetingEvent(title, start, end, loc, desc, participants)

      case "ReminderEvent" =>
        for
          title <- c.downField("title").as[String]
          start <- c.downField("startTime").as[LocalDateTime]
          end <- c.downField("endTime").as[LocalDateTime]
          loc <- c.downField("location").as[String]
          desc <- c.downField("description").as[String]
          reminderMin <- c.downField("reminderMinutes").as[Int]
        yield Event.ReminderEvent(title, start, end, loc, desc, reminderMin)

      case other => Left(DecodingFailure(s"Unknown event type: $other", c.history))
    }

  // Сериализация списка событий в JSON
  def eventsToJson(events: List[Event]): String =
    events.asJson.spaces2

  // Десериализация списка событий из JSON
  def eventsFromJson(json: String): Either[Error, List[Event]] =
    decode[List[Event]](json)

  // CSV сериализация (простая реализация)
  def eventsToCsv(events: List[Event]): String =
    val header = "Type,Title,StartTime,EndTime,Location,Description,Extra"
    val rows = events.map {
      case Event.ClassEvent(title, start, end, loc, desc, subj, teacher) =>
        s"Class,$title,${start.format(dateTimeFormatter)},${end.format(dateTimeFormatter)},$loc,$desc,$subj|$teacher"
      case Event.MeetingEvent(title, start, end, loc, desc, participants) =>
        s"Meeting,$title,${start.format(dateTimeFormatter)},${end.format(dateTimeFormatter)},$loc,$desc,${participants.mkString("|")}"
      case Event.ReminderEvent(title, start, end, loc, desc, reminderMin) =>
        s"Reminder,$title,${start.format(dateTimeFormatter)},${end.format(dateTimeFormatter)},$loc,$desc,$reminderMin"
    }
    (header :: rows).mkString("\n")
