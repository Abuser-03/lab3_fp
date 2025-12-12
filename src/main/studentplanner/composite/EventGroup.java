package studentplanner.composite;

// Композит - компоновщик
// Группа событий
import studentplanner.core.Event;

import java.util.ArrayList;
import java.util.List;

public class EventGroup implements CalendarComponent {
    private List<CalendarComponent> children = new ArrayList<>();
    private String name;

    public EventGroup(String name) {
        this.name = name;
    }

    @Override
    public void add(CalendarComponent component) {
        children.add(component);
    }

    @Override
    public void remove(CalendarComponent component) {
        children.remove(component);
    }

    @Override
    public List<CalendarComponent> getChildren() {
        return new ArrayList<>(children);
    }

    @Override
    public void display() {
        System.out.println("Группа: " + name);
        for (CalendarComponent child : children) {
            child.display();
        }
    }

    @Override
    public List<Event> getEvents() {
        List<Event> events = new ArrayList<>();
        for (CalendarComponent child : children) {
            events.addAll(child.getEvents());
        }
        return events;
    }

    @Override
    public String getName() {
        return name;
    }
}