package studentplanner.composite;

// Компонент - паттерн Компоновщик
// Общий интерфейс для композиции
import studentplanner.core.Event;

import java.util.List;

public interface CalendarComponent {
    void add(CalendarComponent component);
    void remove(CalendarComponent component);
    List<CalendarComponent> getChildren();
    void display();
    List<Event> getEvents();
    String getName();
}