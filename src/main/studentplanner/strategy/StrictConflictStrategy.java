package studentplanner.strategy;

// Строгая стратегия проверки
// Проверяет точное пересечение
import studentplanner.core.Event;

import java.time.LocalDateTime;

public class StrictConflictStrategy implements ConflictCheckStrategy {
    @Override
    public boolean hasConflict(Event event1, Event event2) {
        return !(event1.getEndTime().isBefore(event2.getStartTime()) ||
                event1.getStartTime().isAfter(event2.getEndTime()));
    }
}