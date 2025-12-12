package studentplanner.app;

// Демонстрационная версия ежедневника студента
// Используется для показа работы паттернов
import studentplanner.builder.ClassEventBuilder;
import studentplanner.builder.EventDirector;
import studentplanner.core.ClassEvent;
import studentplanner.core.Event;
import studentplanner.decorator.NotificationDecorator;
import studentplanner.decorator.RecurringEventDecorator;
import studentplanner.factory.EventFactory;
import studentplanner.factory.EventFactoryProvider;
import studentplanner.observer.ConsoleEventObserver;
import studentplanner.strategy.SoftConflictStrategy;
import studentplanner.strategy.StrictConflictStrategy;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public class StudentPlannerDemo {
    public static void main(String[] args) {
        System.out.println("🎓 Добро пожаловать в Ежедневник студента!");
        System.out.println();

        StudentCalendar calendar = new StudentCalendar();

        calendar.addObserver(new ConsoleEventObserver());

        createSampleEvents(calendar);

        calendar.displayDetailedCalendar();

        System.out.println("🔔 Проверка уведомлений о предстоящих событиях:");
        calendar.checkNotifications();

        demonstrateAdvancedFeatures(calendar);

        System.out.println("✅ Программа завершена.");
    }

    private static void createSampleEvents(StudentCalendar calendar) {
        System.out.println("➕ Создание тестовых событий...");

        Map<String, Object> classParams = new HashMap<>();
        classParams.put("subject", "Объектно-ориентированное программирование");
        classParams.put("teacher", "Доц. Петров В.А.");

        EventFactory classFactory = EventFactoryProvider.getFactory("class");
        Event programmingClass = classFactory.createEvent(
                "Лекция по ООП",
                LocalDateTime.now().plusHours(2),
                LocalDateTime.now().plusHours(4),
                "Аудитория 301, Главный корпус",
                "Разбор паттернов проектирования GoF",
                classParams
        );
        calendar.addEvent(programmingClass);

        EventDirector director = new EventDirector();
        Map<String, Object> meetingData = new HashMap<>();
        meetingData.put("title", "Встреча с научным руководителем");
        meetingData.put("startTime", LocalDateTime.now().plusHours(1));
        meetingData.put("endTime", LocalDateTime.now().plusHours(2));
        meetingData.put("location", "Кабинет 405, Научный корпус");
        meetingData.put("description", "Обсуждение курсовой работы");

        Map<String, Object> meetingParams = new HashMap<>();
        meetingParams.put("participants", Arrays.asList("Иванов И.И.", "Сидоров С.С.", "Козлов К.К."));
        meetingData.put("additionalParams", meetingParams);

        Event meeting = director.construct(new ClassEventBuilder(), meetingData);
        calendar.addEvent(meeting);

        Map<String, Object> reminderParams = new HashMap<>();
        reminderParams.put("reminderMinutes", 60);

        EventFactory reminderFactory = EventFactoryProvider.getFactory("reminder");
        Event reminder = reminderFactory.createEvent(
                "Сдать лабораторную работу по Java",
                LocalDateTime.now().plusDays(1).withHour(18).withMinute(0),
                LocalDateTime.now().plusDays(1).withHour(18).withMinute(30),
                "",
                "Не забыть сдать работу по программированию до дедлайна",
                reminderParams
        );
        calendar.addEvent(reminder);

        System.out.println("✅ Тестовые события созданы.\n");
    }

    private static void demonstrateAdvancedFeatures(StudentCalendar calendar) {
        System.out.println("✨ Демонстрация расширенных возможностей:");

        Event baseEvent = new ClassEvent(
                "Практическое занятие",
                LocalDateTime.now().plusHours(5),
                LocalDateTime.now().plusHours(7),
                "Лаборатория 201",
                "Работа с паттернами проектирования",
                "Программная инженерия",
                "Доц. Смирнов А.А."
        );

        Event decoratedEvent = new NotificationDecorator(baseEvent, "email", 30);

        RecurringEventDecorator recurringDecorator = new RecurringEventDecorator(
                decoratedEvent, 7, LocalDate.now().plusWeeks(4)
        );

        calendar.addEvent(recurringDecorator);

        System.out.println("✅ Добавлено повторяющееся событие с уведомлением.");

        System.out.println("\n⏱️  Демонстрация гибкой настройки временных интервалов:");
        java.util.List<LocalDateTime> timePoints = calendar.generateTimePoints(
                LocalDateTime.now(),
                LocalDateTime.now().plusHours(2),
                30
        );

        java.time.format.DateTimeFormatter formatter = java.time.format.DateTimeFormatter.ofPattern("HH:mm");
        System.out.print("Временные точки: ");
        for (int i = 0; i < Math.min(5, timePoints.size()); i++) {
            System.out.print(timePoints.get(i).format(formatter) + " ");
        }
        System.out.println("...");

        System.out.println("\n🔄 Демонстрация стратегий проверки конфликтов:");
        calendar.setConflictStrategy(new StrictConflictStrategy());
        System.out.println("Установлена строгая стратегия проверки конфликтов.");

        calendar.setConflictStrategy(new SoftConflictStrategy());
        System.out.println("Установлена мягкая стратегия проверки конфликтов (с 15-минутным буфером).");

        System.out.println();
    }
}