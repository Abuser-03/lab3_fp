package studentplanner.core;

import studentplanner.visitor.EventVisitor;

import java.time.LocalDateTime;

// Конкретное событие - напоминание
// Работает с временем уведомления
public class ReminderEvent extends BaseEvent {
    private int reminderMinutes;

    public ReminderEvent(String title, LocalDateTime startTime, LocalDateTime endTime,
                         String location, String description, int reminderMinutes) {
        super(title, startTime, endTime, location, description);
        this.reminderMinutes = reminderMinutes;
    }

    public int getReminderMinutes() { return reminderMinutes; }

    @Override
    public void accept(EventVisitor visitor) {
        visitor.visit(this);
    }
}