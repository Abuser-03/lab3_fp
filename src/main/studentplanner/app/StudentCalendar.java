package studentplanner.app;

// Основной класс календаря
// Фасад для всей системы
import studentplanner.composite.CalendarComponent;
import studentplanner.composite.EventComponent;
import studentplanner.composite.EventGroup;
import studentplanner.core.ClassEvent;
import studentplanner.core.Event;
import studentplanner.core.MeetingEvent;
import studentplanner.core.ReminderEvent;
import studentplanner.decorator.RecurringEventDecorator;
import studentplanner.observer.EventNotifier;
import studentplanner.observer.EventObserver;
import studentplanner.persistence.StorageManager;
import studentplanner.strategy.*;
import studentplanner.visitor.EventInfoVisitor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

public class StudentCalendar {
    private CalendarComponent root;
    private EventNotifier notifier;
    private ConflictChecker conflictChecker;
    private TimeIntervalStrategy timeIntervalStrategy;

    public StudentCalendar() {
        this.root = new EventGroup("Ежедневник студента");
        this.notifier = new EventNotifier();
        this.conflictChecker = new ConflictChecker(new SoftConflictStrategy());
        this.timeIntervalStrategy = new FixedIntervalStrategy();
        // Добавляем стандартные группы событий
        this.root.add(new EventGroup("Учебные занятия"));
        this.root.add(new EventGroup("Встречи"));
        this.root.add(new EventGroup("Напоминания"));

        // Загружаем сохраненные данные при запуске
        loadSavedEvents();

        // Автоматически проверяем уведомления при запуске
        checkStartupNotifications();
    }

    public void addEvent(Event event) {
        List<Event> existingEvents = getAllEvents();
        List<Event> conflicts = conflictChecker.findConflicts(event, existingEvents);

        if (!conflicts.isEmpty()) {
            System.out.println("⚠️  Предупреждение: обнаружены конфликты:");
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
            for (Event conflict : conflicts) {
                System.out.println("   - " + conflict.getTitle() + " (" +
                        conflict.getStartTime().format(formatter) + ")");
            }
            System.out.println();
        }

        String eventType = getEventType(event);
        CalendarComponent targetGroup = findGroupByName(eventType);
        if (targetGroup != null) {
            targetGroup.add(new EventComponent(event));
        } else {
            root.add(new EventComponent(event));
        }
    }

    private String getEventType(Event event) {
        if (event instanceof ClassEvent) return "Учебные занятия";
        if (event instanceof MeetingEvent) return "Встречи";
        if (event instanceof ReminderEvent) return "Напоминания";
        return "Прочее";
    }

    private CalendarComponent findGroupByName(String groupName) {
        for (CalendarComponent child : root.getChildren()) {
            if (groupName.equals(child.getName())) {
                return child;
            }
        }
        return null;
    }

    public void addEventGroup(String groupName) {
        root.add(new EventGroup(groupName));
    }

    public List<Event> getAllEvents() {
        List<Event> allEvents = root.getEvents();
        List<Event> recurringEvents = new ArrayList<>();
        for (Event event : allEvents) {
            if (event instanceof RecurringEventDecorator) {
                RecurringEventDecorator decorator = (RecurringEventDecorator) event;
                recurringEvents.addAll(decorator.getRecurringEvents());
            }
        }
        allEvents.addAll(recurringEvents);
        return allEvents;
    }

    public void displayCalendar() {
        System.out.println("📅 ==================== ЕЖЕДНЕВНИК СТУДЕНТА ====================");
        root.display();
        System.out.println("=============================================================");
    }

    public void displayDetailedCalendar() {
        System.out.println("📅 ==================== ДЕТАЛЬНЫЙ ЕЖЕДНЕВНИК ====================");
        EventInfoVisitor visitor = new EventInfoVisitor();
        List<Event> events = getAllEvents();

        events.sort(Comparator.comparing(Event::getStartTime));

        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");
        LocalDate currentDate = null;

        for (Event event : events) {
            LocalDate eventDate = event.getStartTime().toLocalDate();
            if (!eventDate.equals(currentDate)) {
                currentDate = eventDate;
                System.out.println("\n📆 " + currentDate.format(dateFormatter));
                System.out.println("----------------------------------------");
            }
            event.accept(visitor);
            System.out.println();
        }
        System.out.println("==============================================================");
    }

    public void checkNotifications() {
        List<Event> events = getAllEvents();
        notifier.checkUpcomingEvents(events);
        notifier.checkNotificationDecorators(events);
    }

    public void addObserver(EventObserver observer) {
        notifier.addObserver(observer);
    }

    public void setConflictStrategy(ConflictCheckStrategy strategy) {
        conflictChecker.setStrategy(strategy);
    }

    public void setTimeIntervalStrategy(TimeIntervalStrategy strategy) {
        this.timeIntervalStrategy = strategy;
    }

    public List<LocalDateTime> generateTimePoints(LocalDateTime start, LocalDateTime end, int intervalMinutes) {
        return timeIntervalStrategy.generateTimePoints(start, end, intervalMinutes);
    }

    // Добавьте методы для работы с хранением:
    private void loadSavedEvents() {
        try {
            StorageManager storage = StorageManager.getInstance();
            if (storage.hasSavedData()) {
                List<Event> savedEvents = storage.loadEvents();
                System.out.println("📂 Загружено " + savedEvents.size() + " событий из файла");
                // Здесь должна быть логика добавления загруженных событий в календарь
                // Для простоты демонстрации добавим их в основную группу
                for (Event event : savedEvents) {
                    root.add(new EventComponent(event));
                }
            }
        } catch (Exception e) {
            System.out.println("⚠️  Не удалось загрузить сохраненные данные: " + e.getMessage());
        }
    }

    public void saveEvents() {
        try {
            List<Event> allEvents = getAllEvents();
            studentplanner.persistence.StorageManager storage = studentplanner.persistence.StorageManager.getInstance();
            storage.saveEvents(allEvents);
        } catch (Exception e) {
            System.out.println("❌ Ошибка при сохранении данных: " + e.getMessage());
        }
    }
    private void checkStartupNotifications() {
        System.out.println("\n🔔 УВЕДОМЛЕНИЯ О ПРЕДСТОЯЩИХ МЕРОПРИЯТИЯХ:");
        System.out.println("=".repeat(50));

        List<Event> events = getAllEvents();
        boolean hasNotifications = false;

        // Проверяем события, которые скоро начнутся (в течение 2 часов)
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime soon = now.plusHours(2); // Расширяем период до 2 часов для демонстрации

        for (Event event : events) {
            if (event.getStartTime().isAfter(now) && event.getStartTime().isBefore(soon)) {
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
                System.out.println("[УВЕДОМЛЕНИЕ] Скоро начнется мероприятие: " + event.getTitle());
                System.out.println("  🕐 Время: " + event.getStartTime().format(formatter));
                if (!event.getLocation().isEmpty()) {
                    System.out.println("  📍 Место: " + event.getLocation());
                }
                System.out.println("  📝 Описание: " + event.getDescription());
                System.out.println();
                hasNotifications = true;
            }
        }

        if (!hasNotifications) {
            System.out.println("📭 Нет предстоящих мероприятий в ближайшие 2 часа.");
        }

        System.out.println("=".repeat(50));
    }

}
