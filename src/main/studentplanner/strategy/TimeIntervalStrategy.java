package studentplanner.strategy;

// Стратегия временных интервалов
// Интерфейс для генерации временных точек
import java.time.LocalDateTime;
import java.util.List;

public interface TimeIntervalStrategy {
    List<LocalDateTime> generateTimePoints(LocalDateTime start, LocalDateTime end, int intervalMinutes);
}
