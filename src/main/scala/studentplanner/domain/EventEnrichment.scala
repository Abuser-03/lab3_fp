package studentplanner.domain

import java.time.{LocalDate, LocalDateTime}

// События с уведомлениями
case class EventWithNotification(
  event: Event,
  notificationType: String,
  minutesBefore: Int
):
  def shouldNotify(now: LocalDateTime): Boolean =
    val notificationTime = event.startTime.minusMinutes(minutesBefore)
    now.isAfter(notificationTime.minusMinutes(1)) && now.isBefore(event.startTime)

// Повторяющееся событие
case class RecurringEvent(
  event: Event,
  intervalDays: Int,
  endDate: LocalDate
):
  def generateOccurrences: List[Event] =
    def generate(current: LocalDateTime, acc: List[Event]): List[Event] =
      if current.toLocalDate.isAfter(endDate) then acc
      else
        val newEvent = updateEventTime(event, current)
        generate(current.plusDays(intervalDays), newEvent :: acc)

    generate(event.startTime.plusDays(intervalDays), Nil).reverse

  private def updateEventTime(event: Event, newStart: LocalDateTime): Event =
    val duration = java.time.Duration.between(event.startTime, event.endTime)
    val newEnd = newStart.plus(duration)

    event match
      case Event.ClassEvent(t, _, _, l, d, s, teach) =>
        Event.ClassEvent(t, newStart, newEnd, l, d, s, teach)
      case Event.MeetingEvent(t, _, _, l, d, p) =>
        Event.MeetingEvent(t, newStart, newEnd, l, d, p)
      case Event.ReminderEvent(t, _, _, l, d, r) =>
        Event.ReminderEvent(t, newStart, newEnd, l, d, r)

// Элементы календаря
enum CalendarItem:
  case Single(event: Event)
  case Group(name: String, items: List[CalendarItem])

  def events: List[Event] = this match
    case Single(e) => List(e)
    case Group(_, items) => items.flatMap(_.events)

  def display(indent: Int = 0): Unit =
    val prefix = "  " * indent
    this match
      case Single(event) =>
        println(s"$prefix- ${event.title}")
      case Group(name, items) =>
        println(s"$prefix+ $name")
        items.foreach(_.display(indent + 1))

object CalendarItem:
  def group(name: String, items: CalendarItem*): CalendarItem =
    Group(name, items.toList)

  def single(event: Event): CalendarItem =
    Single(event)
