package studentplanner.observer;

// Конкретный наблюдаемый
// Реализует систему уведомлений
import studentplanner.core.Event;
import studentplanner.decorator.NotificationDecorator;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class EventNotifier implements EventObservable {
    private List<EventObserver> observers = new ArrayList<>();

    @Override
    public void addObserver(EventObserver observer) {
        observers.add(observer);
    }

    @Override
    public void removeObserver(EventObserver observer) {
        observers.remove(observer);
    }

    @Override
    public void notifyObservers(Event event, String message) {
        for (EventObserver observer : observers) {
            observer.update(event, message);
        }
    }

    public void checkUpcomingEvents(List<Event> events) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime soon = now.plusMinutes(30);

        for (Event event : events) {
            if (event.getStartTime().isAfter(now) && event.getStartTime().isBefore(soon)) {
                notifyObservers(event, "Скоро начнется событие: " + event.getTitle());
            }
        }
    }

    public void checkNotificationDecorators(List<Event> events) {
        for (Event event : events) {
            if (event instanceof NotificationDecorator) {
                NotificationDecorator decorator = (NotificationDecorator) event;
                if (decorator.shouldNotify()) {
                    notifyObservers(event, "Напоминание: " + event.getTitle() +
                            " начнется через " + decorator.getMinutesBefore() + " минут");
                }
            }
        }
    }
}