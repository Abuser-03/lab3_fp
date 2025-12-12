package studentplanner.domain

import java.time.{LocalDate, LocalDateTime}

// Типы событий
enum Event:
  case ClassEvent(
    title: String,
    startTime: LocalDateTime,
    endTime: LocalDateTime,
    location: String,
    description: String,
    subject: String,
    teacher: String
  )

  case MeetingEvent(
    title: String,
    startTime: LocalDateTime,
    endTime: LocalDateTime,
    location: String,
    description: String,
    participants: List[String]
  )

  case ReminderEvent(
    title: String,
    startTime: LocalDateTime,
    endTime: LocalDateTime,
    location: String,
    description: String,
    reminderMinutes: Int
  )

// Общие методы для всех событий
extension (event: Event)
  def title: String = event match
    case Event.ClassEvent(t, _, _, _, _, _, _) => t
    case Event.MeetingEvent(t, _, _, _, _, _) => t
    case Event.ReminderEvent(t, _, _, _, _, _) => t

  def startTime: LocalDateTime = event match
    case Event.ClassEvent(_, s, _, _, _, _, _) => s
    case Event.MeetingEvent(_, s, _, _, _, _) => s
    case Event.ReminderEvent(_, s, _, _, _, _) => s

  def endTime: LocalDateTime = event match
    case Event.ClassEvent(_, _, e, _, _, _, _) => e
    case Event.MeetingEvent(_, _, e, _, _, _) => e
    case Event.ReminderEvent(_, _, e, _, _, _) => e

  def location: String = event match
    case Event.ClassEvent(_, _, _, l, _, _, _) => l
    case Event.MeetingEvent(_, _, _, l, _, _) => l
    case Event.ReminderEvent(_, _, _, l, _, _) => l

  def description: String = event match
    case Event.ClassEvent(_, _, _, _, d, _, _) => d
    case Event.MeetingEvent(_, _, _, _, d, _) => d
    case Event.ReminderEvent(_, _, _, _, d, _) => d

object Event:
  // Методы для создания событий
  def createClass(
    title: String,
    startTime: LocalDateTime,
    endTime: LocalDateTime,
    location: String = "",
    description: String = "",
    subject: String,
    teacher: String
  ): Event =
    ClassEvent(title, startTime, endTime, location, description, subject, teacher)

  def createMeeting(
    title: String,
    startTime: LocalDateTime,
    endTime: LocalDateTime,
    location: String = "",
    description: String = "",
    participants: List[String]
  ): Event =
    MeetingEvent(title, startTime, endTime, location, description, participants)

  def createReminder(
    title: String,
    startTime: LocalDateTime,
    endTime: LocalDateTime,
    location: String = "",
    description: String = "",
    reminderMinutes: Int = 15
  ): Event =
    ReminderEvent(title, startTime, endTime, location, description, reminderMinutes)
