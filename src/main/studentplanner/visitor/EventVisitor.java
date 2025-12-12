package studentplanner.visitor;

import studentplanner.core.ClassEvent;
import studentplanner.core.MeetingEvent;
import studentplanner.core.ReminderEvent;
import studentplanner.decorator.NotificationDecorator;

// Посетитель - паттерн Посетитель
// Интерфейс для операций над событиями
public interface EventVisitor {
    void visit(ClassEvent classEvent);
    void visit(MeetingEvent meetingEvent);
    void visit(ReminderEvent reminderEvent);
    default void visitNotification(NotificationDecorator decorator) {
        System.out.println("Уведомление для события: " + decorator.getTitle());
    }
}
