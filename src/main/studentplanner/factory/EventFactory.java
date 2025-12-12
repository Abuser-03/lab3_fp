package studentplanner.factory;

// Абстрактная фабрика - паттерн Фабричный метод
// Определяет интерфейс для создания событий
import studentplanner.core.Event;

import java.time.LocalDateTime;
import java.util.Map;

public abstract class EventFactory {
    public abstract Event createEvent(String title, LocalDateTime startTime,
                                      LocalDateTime endTime, String location,
                                      String description, Map<String, Object> additionalParams);
}