package studentplanner.strategy;

// Контекст стратегии
// Использует стратегии проверки
import studentplanner.core.Event;

import java.util.ArrayList;
import java.util.List;

public class ConflictChecker {
    private ConflictCheckStrategy strategy;

    public ConflictChecker(ConflictCheckStrategy strategy) {
        this.strategy = strategy;
    }

    public void setStrategy(ConflictCheckStrategy strategy) {
        this.strategy = strategy;
    }

    public boolean hasConflict(Event event1, Event event2) {
        return strategy.hasConflict(event1, event2);
    }

    public List<Event> findConflicts(Event newEvent, List<Event> existingEvents) {
        List<Event> conflicts = new ArrayList<>();
        for (Event existing : existingEvents) {
            if (hasConflict(newEvent, existing)) {
                conflicts.add(existing);
            }
        }
        return conflicts;
    }
}