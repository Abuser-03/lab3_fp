package studentplanner.serialization;

import studentplanner.core.Event;

import java.util.List;

/**
 * КОНКРЕТНАЯ СТРАТЕГИЯ СЕРИАЛИЗАЦИИ
 * Паттерн: СТРАТЕГИЯ
 * Реализация сериализации в формате CSV
 */
public class CsvEventSerializer implements EventSerializer {

    @Override
    public String serialize(List<Event> events) {
        StringBuilder csv = new StringBuilder();
        // Заголовок CSV
        csv.append("Type,Title,StartTime,EndTime,Location,Description\n");

        for (Event event : events) {
            csv.append(getEventType(event)).append(",");
            csv.append("\"").append(escapeCsv(event.getTitle())).append("\",");
            csv.append(event.getStartTime().toString()).append(",");
            csv.append(event.getEndTime().toString()).append(",");
            csv.append("\"").append(escapeCsv(event.getLocation())).append("\",");
            csv.append("\"").append(escapeCsv(event.getDescription())).append("\"\n");
        }

        return csv.toString();
    }

    @Override
    public List<Event> deserialize(String data) {
        // Упрощенная реализация
        return new java.util.ArrayList<>();
    }

    @Override
    public String getFileExtension() {
        return ".csv";
    }

    private String getEventType(Event event) {
        return event.getClass().getSimpleName();
    }

    private String escapeCsv(String str) {
        if (str == null) return "";
        return str.replace("\"", "\"\"");
    }
}
