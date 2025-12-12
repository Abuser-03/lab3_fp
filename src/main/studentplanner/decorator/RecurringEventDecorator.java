package studentplanner.decorator;

// Декоратор повторяющихся событий
// Добавляет функциональность повторения
import studentplanner.core.ClassEvent;
import studentplanner.core.Event;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class RecurringEventDecorator extends EventDecorator {
    private int repeatIntervalDays;
    private LocalDate endDate;

    public RecurringEventDecorator(Event event, int repeatIntervalDays, LocalDate endDate) {
        super(event);
        this.repeatIntervalDays = repeatIntervalDays;
        this.endDate = endDate;
    }

    @Override
    public boolean isRecurring() {
        return true;
    }

    public List<Event> getRecurringEvents() {
        List<Event> events = new ArrayList<>();
        LocalDateTime currentStart = getStartTime();
        LocalDateTime currentEnd = getEndTime();

        while (!currentStart.toLocalDate().isAfter(endDate)) {
            events.add(new ClassEvent(
                    "Повтор: " + getTitle(),
                    currentStart,
                    currentEnd,
                    getLocation(),
                    getDescription(),
                    "Повторяющееся событие",
                    ""
            ));
            currentStart = currentStart.plusDays(repeatIntervalDays);
            currentEnd = currentEnd.plusDays(repeatIntervalDays);
        }

        return events;
    }

    public int getRepeatIntervalDays() { return repeatIntervalDays; }
    public LocalDate getEndDate() { return endDate; }
}
