package studentplanner.visitor;

// Конкретный посетитель
// Реализует вывод информации о событиях
import studentplanner.core.ClassEvent;
import studentplanner.core.MeetingEvent;
import studentplanner.core.ReminderEvent;
import studentplanner.decorator.NotificationDecorator;

import java.time.format.DateTimeFormatter;

public class EventInfoVisitor implements EventVisitor {
    @Override
    public void visit(ClassEvent classEvent) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
        System.out.println("📘 Занятие: " + classEvent.getTitle());
        System.out.println("   Предмет: " + classEvent.getSubject());
        System.out.println("   Преподаватель: " + classEvent.getTeacher());
        System.out.println("   Время: " + classEvent.getStartTime().format(formatter) +
                " - " + classEvent.getEndTime().format(formatter));
        if (!classEvent.getLocation().isEmpty()) {
            System.out.println("   Место: " + classEvent.getLocation());
        }
        if (!classEvent.getDescription().isEmpty()) {
            System.out.println("   Описание: " + classEvent.getDescription());
        }
    }

    @Override
    public void visit(MeetingEvent meetingEvent) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
        System.out.println("👥 Встреча: " + meetingEvent.getTitle());
        System.out.println("   Участники: " + String.join(", ", meetingEvent.getParticipants()));
        System.out.println("   Время: " + meetingEvent.getStartTime().format(formatter) +
                " - " + meetingEvent.getEndTime().format(formatter));
        if (!meetingEvent.getLocation().isEmpty()) {
            System.out.println("   Место: " + meetingEvent.getLocation());
        }
        if (!meetingEvent.getDescription().isEmpty()) {
            System.out.println("   Описание: " + meetingEvent.getDescription());
        }
    }

    @Override
    public void visit(ReminderEvent reminderEvent) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
        System.out.println("⏰ Напоминание: " + reminderEvent.getTitle());
        System.out.println("   За " + reminderEvent.getReminderMinutes() + " минут");
        System.out.println("   Время: " + reminderEvent.getStartTime().format(formatter));
        if (!reminderEvent.getDescription().isEmpty()) {
            System.out.println("   Описание: " + reminderEvent.getDescription());
        }
    }

    @Override
    public void visitNotification(NotificationDecorator decorator) {
        System.out.println("🔔 Уведомление для события: " + decorator.getTitle() +
                " (за " + decorator.getMinutesBefore() + " минут)");
    }
}
