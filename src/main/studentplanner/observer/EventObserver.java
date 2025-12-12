package studentplanner.observer;

import studentplanner.core.Event;

// Наблюдатель - паттерн Наблюдатель
// Интерфейс для получения уведомлений
public interface EventObserver {
    void update(Event event, String message);
}
