package studentplanner.observer;

// Конкретный наблюдатель
// Выводит уведомления в консоль
import studentplanner.core.Event;

import java.time.format.DateTimeFormatter;

public class ConsoleEventObserver implements EventObserver {
    @Override
    public void update(Event event, String message) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
        System.out.println("[УВЕДОМЛЕНИЕ] " + message);
        System.out.println("  Время: " + event.getStartTime().format(formatter));
        if (!event.getLocation().isEmpty()) {
            System.out.println("  Место: " + event.getLocation());
        }
        System.out.println();
    }
}
