package studentplanner.composite;

// Лист - компоновщик
// Представляет отдельное событие
import studentplanner.core.Event;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class EventComponent implements CalendarComponent {
    private Event event;

    public EventComponent(Event event) {
        this.event = event;
    }

    @Override
    public void add(CalendarComponent component) {
        throw new UnsupportedOperationException("Невозможно добавить к листу");
    }

    @Override
    public void remove(CalendarComponent component) {
        throw new UnsupportedOperationException("Невозможно удалить из листа");
    }

    @Override
    public List<CalendarComponent> getChildren() {
        return new ArrayList<>();
    }

    @Override
    public void display() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
        System.out.println("  Событие: " + event.getTitle() +
                " с " + event.getStartTime().format(formatter) +
                " по " + event.getEndTime().format(formatter) +
                (event.getLocation().isEmpty() ? "" : " в " + event.getLocation()));
    }

    @Override
    public List<Event> getEvents() {
        return Arrays.asList(event);
    }

    @Override
    public String getName() {
        return event.getTitle();
    }

    public Event getEvent() {
        return event;
    }
}
