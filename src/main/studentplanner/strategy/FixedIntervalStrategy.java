package studentplanner.strategy;

// Стратегия фиксированного интервала
// Генерирует точки с фиксированным интервалом
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class FixedIntervalStrategy implements TimeIntervalStrategy {
    @Override
    public List<LocalDateTime> generateTimePoints(LocalDateTime start, LocalDateTime end, int intervalMinutes) {
        List<LocalDateTime> points = new ArrayList<>();
        LocalDateTime current = start;
        while (!current.isAfter(end)) {
            points.add(current);
            current = current.plusMinutes(intervalMinutes);
        }
        return points;
    }
}
