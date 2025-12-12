package studentplanner.decorator;

// Декоратор уведомлений
// Добавляет функциональность уведомлений
import studentplanner.core.Event;
import studentplanner.visitor.EventVisitor;

import java.time.LocalDateTime;

public class NotificationDecorator extends EventDecorator {
    private String notificationType;
    private int minutesBefore;

    public NotificationDecorator(Event event, String notificationType, int minutesBefore) {
        super(event);
        this.notificationType = notificationType;
        this.minutesBefore = minutesBefore;
    }

    public String getNotificationType() { return notificationType; }
    public int getMinutesBefore() { return minutesBefore; }

    public boolean shouldNotify() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime notificationTime = getStartTime().minusMinutes(minutesBefore);
        return now.isAfter(notificationTime.minusMinutes(1)) && now.isBefore(getStartTime());
    }

    @Override
    public void accept(EventVisitor visitor) {
        visitor.visitNotification(this);
    }
}
