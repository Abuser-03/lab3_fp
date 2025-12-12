package studentplanner.strategy;

// Мягкая стратегия проверки
// Проверяет пересечение с буфером
import studentplanner.core.Event;

import java.time.LocalDateTime;

public class SoftConflictStrategy implements ConflictCheckStrategy {
    @Override
    public boolean hasConflict(Event event1, Event event2) {
        LocalDateTime start1 = event1.getStartTime().minusMinutes(15);
        LocalDateTime end1 = event1.getEndTime().plusMinutes(15);
        LocalDateTime start2 = event2.getStartTime().minusMinutes(15);
        LocalDateTime end2 = event2.getEndTime().plusMinutes(15);

        return !(end1.isBefore(start2) || start1.isAfter(end2));
    }
}
