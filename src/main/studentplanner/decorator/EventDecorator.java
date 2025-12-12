package studentplanner.decorator;

import studentplanner.core.Event;
import studentplanner.visitor.EventVisitor;

// Базовый декоратор - паттерн Декоратор
// Добавляет функциональность к событиям
public abstract class EventDecorator implements Event {
    protected Event event;

    public EventDecorator(Event event) {
        this.event = event;
    }

    @Override
    public String getTitle() { return event.getTitle(); }
    @Override
    public java.time.LocalDateTime getStartTime() { return event.getStartTime(); }
    @Override
    public java.time.LocalDateTime getEndTime() { return event.getEndTime(); }
    @Override
    public String getLocation() { return event.getLocation(); }
    @Override
    public String getDescription() { return event.getDescription(); }
    @Override
    public void accept(EventVisitor visitor) { event.accept(visitor); }
    @Override
    public boolean isRecurring() { return event.isRecurring(); }
}