package studentplanner.core;

// Базовый интерфейс для всех событий
// Паттерн: общий интерфейс для полиморфизма
import studentplanner.visitor.EventVisitor;

import java.time.LocalDateTime;

public interface Event {
    String getTitle();
    LocalDateTime getStartTime();
    LocalDateTime getEndTime();
    String getLocation();
    String getDescription();
    void accept(EventVisitor visitor);
    boolean isRecurring();
}