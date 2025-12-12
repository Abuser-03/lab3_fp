package studentplanner.factory;

import studentplanner.core.Event;
import studentplanner.core.ReminderEvent;

import java.time.LocalDateTime;
import java.util.Map;

// Конкретная фабрика для напоминаний
// Устанавливает значение по умолчанию
public class ReminderEventFactory extends EventFactory {
    @Override
    public Event createEvent(String title, LocalDateTime startTime,
                             LocalDateTime endTime, String location,
                             String description, Map<String, Object> additionalParams) {
        Integer reminderMinutes = (Integer) additionalParams.get("reminderMinutes");
        if (reminderMinutes == null) reminderMinutes = 15;
        return new ReminderEvent(title, startTime, endTime, location, description, reminderMinutes);
    }
}