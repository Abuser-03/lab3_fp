package studentplanner.builder;

import studentplanner.core.ClassEvent;
import studentplanner.core.Event;

import java.time.LocalDateTime;
import java.util.Map;

// Конкретный строитель для занятий
// Реализует текучий интерфейс
public class ClassEventBuilder implements EventBuilder {
    private String title;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String location;
    private String description;
    private String subject;
    private String teacher;

    @Override
    public EventBuilder setTitle(String title) {
        this.title = title;
        return this;
    }

    @Override
    public EventBuilder setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
        return this;
    }

    @Override
    public EventBuilder setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
        return this;
    }

    @Override
    public EventBuilder setLocation(String location) {
        this.location = location;
        return this;
    }

    @Override
    public EventBuilder setDescription(String description) {
        this.description = description;
        return this;
    }

    @Override
    public EventBuilder setAdditionalParams(Map<String, Object> params) {
        this.subject = (String) params.get("subject");
        this.teacher = (String) params.get("teacher");
        return this;
    }

    @Override
    public Event build() {
        return new ClassEvent(title, startTime, endTime, location, description, subject, teacher);
    }
}