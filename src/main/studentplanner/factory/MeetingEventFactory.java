package studentplanner.factory;

// Конкретная фабрика для встреч
// Обрабатывает список участников
import studentplanner.core.Event;
import studentplanner.core.MeetingEvent;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public class MeetingEventFactory extends EventFactory {
    @Override
    public Event createEvent(String title, LocalDateTime startTime,
                             LocalDateTime endTime, String location,
                             String description, Map<String, Object> additionalParams) {
        @SuppressWarnings("unchecked")
        List<String> participants = (List<String>) additionalParams.get("participants");
        return new MeetingEvent(title, startTime, endTime, location, description, participants);
    }
}