package studentplanner.core;

// Абстрактный базовый класс событий
// Использует наследование для общего функционала
import java.time.LocalDateTime;

public abstract class BaseEvent implements Event {
    protected String title;
    protected LocalDateTime startTime;
    protected LocalDateTime endTime;
    protected String location;
    protected String description;

    public BaseEvent(String title, LocalDateTime startTime, LocalDateTime endTime,
                     String location, String description) {
        this.title = title;
        this.startTime = startTime;
        this.endTime = endTime;
        this.location = location;
        this.description = description;
    }

    @Override
    public String getTitle() { return title; }
    @Override
    public LocalDateTime getStartTime() { return startTime; }
    @Override
    public LocalDateTime getEndTime() { return endTime; }
    @Override
    public String getLocation() { return location; }
    @Override
    public String getDescription() { return description; }
    @Override
    public boolean isRecurring() { return false; }
}