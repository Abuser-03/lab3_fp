package studentplanner.factory;

import studentplanner.core.ClassEvent;
import studentplanner.core.Event;

import java.time.LocalDateTime;
import java.util.Map;

// Конкретная фабрика для занятий
// Реализует создание ClassEvent
public class ClassEventFactory extends EventFactory {
    @Override
    public Event createEvent(String title, LocalDateTime startTime,
                             LocalDateTime endTime, String location,
                             String description, Map<String, Object> additionalParams) {
        String subject = (String) additionalParams.get("subject");
        String teacher = (String) additionalParams.get("teacher");
        return new ClassEvent(title, startTime, endTime, location, description, subject, teacher);
    }
}