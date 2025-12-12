package studentplanner.serialization;

import studentplanner.core.Event;

import java.util.List;

/**
 * СТРАТЕГИЯ СЕРИАЛИЗАЦИИ
 * Паттерн: СТРАТЕГИЯ
 * Определяет интерфейс для различных форматов сериализации
 */
public interface EventSerializer {
    String serialize(List<Event> events);
    List<Event> deserialize(String data);
    String getFileExtension();
}