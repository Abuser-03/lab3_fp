package studentplanner.builder;

// Интерфейс строителя - паттерн Строитель
// Определяет шаги построения объекта
import studentplanner.core.Event;

import java.time.LocalDateTime;
import java.util.Map;

public interface EventBuilder {
    EventBuilder setTitle(String title);
    EventBuilder setStartTime(LocalDateTime startTime);
    EventBuilder setEndTime(LocalDateTime endTime);
    EventBuilder setLocation(String location);
    EventBuilder setDescription(String description);
    EventBuilder setAdditionalParams(Map<String, Object> params);
    Event build();
}