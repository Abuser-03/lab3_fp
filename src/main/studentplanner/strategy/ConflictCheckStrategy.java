package studentplanner.strategy;

import studentplanner.core.Event;

// Стратегия проверки конфликтов - паттерн Стратегия
// Интерфейс для алгоритмов проверки
public interface ConflictCheckStrategy {
    boolean hasConflict(Event event1, Event event2);
}
