package studentplanner.services

import studentplanner.domain.*
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

// Календарь событий
case class Calendar(
  items: List[CalendarItem],
  conflictStrategy: ConflictStrategy = ConflictStrategies.soft,
  timeIntervalStrategy: TimeIntervalStrategy = TimeIntervalStrategies.fixed
):
  // Кэшируем часто используемые вычисления
  lazy val allEvents: List[Event] = items.flatMap(_.events)
  lazy val sortedEvents: List[Event] = allEvents.sortBy(_.startTime)
  lazy val eventsByDate: Map[java.time.LocalDate, List[Event]] =
    allEvents.groupBy(_.startTime.toLocalDate)

  def addEvent(event: Event, onConflict: List[Event] => Unit = _ => ()): Calendar =
    val conflicts = findConflicts(event)
    if conflicts.nonEmpty then onConflict(conflicts)

    copy(items = items :+ CalendarItem.single(event))

  def addGroup(name: String, events: List[Event]): Calendar =
    val group = CalendarItem.group(name, events.map(CalendarItem.single)*)
    copy(items = items :+ group)

  def findConflicts(event: Event): List[Event] =
    allEvents.filter(e => e != event && conflictStrategy(event, e))

  // С .view для оптимизации на больших календарях
  def findConflictsLazy(event: Event): List[Event] =
    allEvents.view
      .filter(e => e != event && conflictStrategy(event, e))
      .toList

  def hasConflict(event: Event): Boolean =
    allEvents.view.exists(e => e != event && conflictStrategy(event, e))

  def generateTimePoints(start: LocalDateTime, end: LocalDateTime, interval: Int): List[LocalDateTime] =
    timeIntervalStrategy(start, end, interval)

  def eventsInRange(start: LocalDateTime, end: LocalDateTime): List[Event] =
    allEvents.view
      .filter(e => !e.startTime.isBefore(start) && !e.startTime.isAfter(end))
      .toList

  def withConflictStrategy(strategy: ConflictStrategy): Calendar =
    copy(conflictStrategy = strategy)

  def withTimeIntervalStrategy(strategy: TimeIntervalStrategy): Calendar =
    copy(timeIntervalStrategy = strategy)

  def display(): Unit =
    println("=" * 60)
    println("ЕЖЕДНЕВНИК СТУДЕНТА")
    println("=" * 60)
    items.foreach(_.display())
    println("=" * 60)

  def displayDetailed()(using formatter: EventFormatter[String]): Unit =
    println("=" * 60)
    println("ДЕТАЛЬНЫЙ ЕЖЕДНЕВНИК")
    println("=" * 60)

    val sorted = allEvents.sortBy(_.startTime)
    val dateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")

    sorted.groupBy(_.startTime.toLocalDate).foreach { case (date, events) =>
      println(s"\n📆 ${date.format(dateFormatter)}")
      println("-" * 40)
      events.foreach { event =>
        println(EventFormatter.format(event))
      }
    }
    println("=" * 60)

object Calendar:
  def empty: Calendar = Calendar(List.empty)

  def withDefaultGroups: Calendar = Calendar(List(
    CalendarItem.group("Учебные занятия"),
    CalendarItem.group("Встречи"),
    CalendarItem.group("Напоминания")
  ))
