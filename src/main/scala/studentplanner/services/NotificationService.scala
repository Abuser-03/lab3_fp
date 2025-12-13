package studentplanner.services

import studentplanner.domain.*
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

// Сервис уведомлений
object NotificationService:
  type NotificationHandler = (Event, String) => Unit

  def checkUpcoming(
    events: List[Event],
    now: LocalDateTime = LocalDateTime.now(),
    withinHours: Int = 2
  ): List[(Event, String)] =
    val soon = now.plusHours(withinHours)
    val formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")

    // ближайшие часы
    val upcomingEvents = events.filter { event =>
      val isAfterNow = event.startTime.isAfter(now)
      val isBeforeSoon = event.startTime.isBefore(soon)
      isAfterNow && isBeforeSoon
    }

    // для каждого события сообщение
    val notifications = upcomingEvents.map { event =>
      val message = formatUpcomingMessage(event, formatter)
      (event, message)
    }

    notifications

  def checkNotificationDecorators(
    enrichedEvents: List[EventWithNotification],
    now: LocalDateTime = LocalDateTime.now()
  ): List[(Event, String)] =
    // Шаг 1: Фильтруем события "сейчас"
    val eventsToNotify = enrichedEvents.filter { enriched =>
      enriched.shouldNotify(now)
    }

    // Формируем уведомления
    val notifications = eventsToNotify.map { enriched =>
      val message = formatNotificationMessage(enriched)
      (enriched.event, message)
    }

    notifications

  def notify(
    events: List[(Event, String)],
    handler: NotificationHandler
  ): Unit =
    events.foreach { case (event, message) =>
      handler(event, message)
    }

  def displayNotifications(events: List[Event], withinHours: Int = 2): Unit =
    val notifications = checkUpcoming(events, withinHours = withinHours)

    println("\n" + "=" * 50)
    println("УВЕДОМЛЕНИЯ О ПРЕДСТОЯЩИХ МЕРОПРИЯТИЯХ")
    println("=" * 50)

    if notifications.isEmpty then
      println(s" Нет предстоящих мероприятий в ближайшие $withinHours часа.")
    else
      notifications.foreach { case (event, message) =>
        println(s"[УВЕДОМЛЕНИЕ] $message")
        println()
      }

    println("=" * 50)

  private def formatUpcomingMessage(event: Event, formatter: DateTimeFormatter): String =
    
    val allLines = List(
      s"Скоро начнется мероприятие: ${event.title}",
      s"  🕐 Время: ${event.startTime.format(formatter)}",
      if event.location.nonEmpty then s"  📍 Место: ${event.location}" else "",
      s"  📝 Описание: ${event.description}"
    )
    
    val nonEmptyLines = allLines.filter(_.nonEmpty)

    
    val message = nonEmptyLines.mkString("\n")
    message

  private def formatNotificationMessage(enriched: EventWithNotification): String =
    val formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")
    s"""
       |Уведомление (${enriched.notificationType}): ${enriched.event.title}
       |  Время начала: ${enriched.event.startTime.format(formatter)}
       |  Напомнить за: ${enriched.minutesBefore} минут
       |  ${enriched.event.description}
       |""".stripMargin.trim

  val consoleHandler: NotificationHandler = (event, message) =>
    println(s"[NOTIFICATION] $message")

  val emailHandler: NotificationHandler = (event, message) =>
    println(s"[EMAIL] Отправка email: ${event.title}")

  val pushHandler: NotificationHandler = (event, message) =>
    println(s"[PUSH] Отправка push-уведомления: ${event.title}")

  def combine(handlers: NotificationHandler*): NotificationHandler =
    (event, message) => handlers.foreach(_(event, message))
