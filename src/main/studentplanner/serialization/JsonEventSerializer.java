package studentplanner.serialization;

import studentplanner.core.ClassEvent;
import studentplanner.core.Event;
import studentplanner.core.MeetingEvent;
import studentplanner.core.ReminderEvent;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * КОНКРЕТНАЯ СТРАТЕГИЯ СЕРИАЛИЗАЦИИ
 * Паттерн: СТРАТЕГИЯ
 * Реализация сериализации в формате JSON
 */
public class JsonEventSerializer implements EventSerializer {

    @Override
    public String serialize(List<Event> events) {
        StringBuilder json = new StringBuilder();
        json.append("[\n");

        for (int i = 0; i < events.size(); i++) {
            Event event = events.get(i);
            json.append("  {\n");
            json.append("    \"type\": \"").append(getEventType(event)).append("\",\n");
            json.append("    \"title\": \"").append(escapeJson(event.getTitle())).append("\",\n");
            json.append("    \"startTime\": \"").append(event.getStartTime().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)).append("\",\n");
            json.append("    \"endTime\": \"").append(event.getEndTime().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)).append("\",\n");
            json.append("    \"location\": \"").append(escapeJson(event.getLocation())).append("\",\n");
            json.append("    \"description\": \"").append(escapeJson(event.getDescription())).append("\"");

            // Дополнительные поля для конкретных типов
            if (event instanceof ClassEvent) {
                ClassEvent classEvent = (ClassEvent) event;
                json.append(",\n");
                json.append("    \"subject\": \"").append(escapeJson(classEvent.getSubject())).append("\",\n");
                json.append("    \"teacher\": \"").append(escapeJson(classEvent.getTeacher())).append("\"\n");
            } else if (event instanceof MeetingEvent) {
                MeetingEvent meetingEvent = (MeetingEvent) event;
                json.append(",\n");
                json.append("    \"participants\": [");
                List<String> participants = meetingEvent.getParticipants();
                for (int j = 0; j < participants.size(); j++) {
                    json.append("\"").append(escapeJson(participants.get(j))).append("\"");
                    if (j < participants.size() - 1) json.append(", ");
                }
                json.append("]\n");
            } else if (event instanceof ReminderEvent) {
                ReminderEvent reminderEvent = (ReminderEvent) event;
                json.append(",\n");
                json.append("    \"reminderMinutes\": ").append(reminderEvent.getReminderMinutes()).append("\n");
            } else {
                json.append("\n");
            }

            json.append("  }");
            if (i < events.size() - 1) json.append(",");
            json.append("\n");
        }

        json.append("]");
        return json.toString();
    }

    @Override
    public List<Event> deserialize(String data) {
        List<Event> events = new ArrayList<>();
        // Упрощенная реализация десериализации
        // В реальном проекте лучше использовать библиотеку JSON
        return events;
    }

    @Override
    public String getFileExtension() {
        return ".json";
    }

    private String getEventType(Event event) {
        if (event instanceof ClassEvent) return "class";
        if (event instanceof MeetingEvent) return "meeting";
        if (event instanceof ReminderEvent) return "reminder";
        return "event";
    }

    private String escapeJson(String str) {
        if (str == null) return "";
        return str.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}