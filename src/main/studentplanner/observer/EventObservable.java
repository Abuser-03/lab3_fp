package studentplanner.observer;

import studentplanner.core.Event;

// Наблюдаемый - паттерн Наблюдатель
// Интерфейс для управления наблюдателями
public interface EventObservable {
    void addObserver(EventObserver observer);
    void removeObserver(EventObserver observer);
    void notifyObservers(Event event, String message);
}