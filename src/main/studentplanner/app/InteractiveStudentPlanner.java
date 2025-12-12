package studentplanner.app;

// Интерактивная версия ежедневника студента
// Боевая версия с интерактивным меню и непрерывной работой
import studentplanner.builder.ClassEventBuilder;
import studentplanner.builder.EventDirector;
import studentplanner.core.ClassEvent;
import studentplanner.core.Event;
import studentplanner.core.MeetingEvent;
import studentplanner.core.ReminderEvent;
import studentplanner.decorator.NotificationDecorator;
import studentplanner.decorator.RecurringEventDecorator;
import studentplanner.factory.EventFactory;
import studentplanner.factory.EventFactoryProvider;
import studentplanner.observer.ConsoleEventObserver;
import studentplanner.persistence.StorageManager;
import studentplanner.strategy.FixedIntervalStrategy;
import studentplanner.strategy.SoftConflictStrategy;
import studentplanner.strategy.StrictConflictStrategy;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;

public class InteractiveStudentPlanner {
    private StudentCalendar calendar;
    private Scanner scanner;
    private boolean running;

    public InteractiveStudentPlanner() {
        this.calendar = new StudentCalendar();
        this.scanner = new Scanner(System.in);
        this.running = true;

        // Добавляем наблюдателя для уведомлений
        calendar.addObserver(new ConsoleEventObserver());
    }

    public void run() {
        System.out.println("🎓 Добро пожаловать в Ежедневник студента!");
        System.out.println("Текущее время: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")));
        System.out.println();

        // Добавляем демонстрационные события
        addDemoEvents();

        while (running) {
            showMainMenu();
            int choice = getIntInput();

            switch (choice) {
                case 1:
                    addEventMenu();
                    break;
                case 2:
                    viewCalendar();
                    break;
                case 3:
                    checkNotifications();
                    break;
                case 4:
                    configureSettings();
                    break;
                case 5:
                    addDemoEvents();
                    break;
                case 6:
                    saveData();
                    break;
                case 0:
                    saveData(); // Автоматическое сохранение при выходе
                    running = false;
                    System.out.println("👋 До свидания! Спасибо за использование Ежедневника студента!");
                    break;
                default:
                    System.out.println("❌ Неверный выбор. Попробуйте снова.");
            }

            if (running) {
                System.out.println("\nНажмите Enter для продолжения...");
                scanner.nextLine();
            }
        }

        scanner.close();
    }

    private void showMainMenu() {
        System.out.println("\n" + "=".repeat(50));
        System.out.println("📋 ГЛАВНОЕ МЕНЮ");
        System.out.println("=".repeat(50));
        System.out.println("1. 📝 Добавить событие");
        System.out.println("2. 📅 Просмотреть календарь");
        System.out.println("3. 🔔 Проверить уведомления");
        System.out.println("4. ⚙️  Настройки");
        System.out.println("5. 🎯 Добавить демо-события");
        System.out.println("6. 💾 Сохранить данные");
        System.out.println("0. 🚪 Выход");
        System.out.println("=".repeat(50));
        System.out.print("Выберите действие: ");
    }

    private void addEventMenu() {
        System.out.println("\n➕ ДОБАВЛЕНИЕ СОБЫТИЯ");
        System.out.println("-".repeat(30));
        System.out.println("1. 📘 Учебное занятие");
        System.out.println("2. 👥 Встреча");
        System.out.println("3. ⏰ Напоминание");
        System.out.print("Выберите тип события: ");

        int type = getIntInput();
        Event event = null;

        switch (type) {
            case 1:
                event = createClassEvent();
                break;
            case 2:
                event = createMeetingEvent();
                break;
            case 3:
                event = createReminderEvent();
                break;
            default:
                System.out.println("❌ Неверный тип события.");
                return;
        }

        if (event != null) {
            // Спрашиваем о повторении
            event = askForRecurring(event);

            // Спрашиваем об уведомлениях
            event = askForNotification(event);

            calendar.addEvent(event);
            calendar.saveEvents(); // Автоматическое сохранение после добавления
            System.out.println("✅ Событие успешно добавлено!");
        }
    }

    private Event createClassEvent() {
        try {
            System.out.print("Название занятия: ");
            String title = scanner.nextLine();

            LocalDateTime startTime = getDateTimeInput("Дата и время начала (dd.MM.yyyy HH:mm)");
            LocalDateTime endTime = getDateTimeInput("Дата и время окончания (dd.MM.yyyy HH:mm)");

            System.out.print("Место проведения: ");
            String location = scanner.nextLine();

            System.out.print("Описание: ");
            String description = scanner.nextLine();

            System.out.print("Предмет: ");
            String subject = scanner.nextLine();

            System.out.print("Преподаватель: ");
            String teacher = scanner.nextLine();

            return new ClassEvent(title, startTime, endTime, location, description, subject, teacher);
        } catch (Exception e) {
            System.out.println("❌ Ошибка при создании занятия: " + e.getMessage());
            return null;
        }
    }

    private Event createMeetingEvent() {
        try {
            System.out.print("Название встречи: ");
            String title = scanner.nextLine();

            LocalDateTime startTime = getDateTimeInput("Дата и время начала (dd.MM.yyyy HH:mm)");
            LocalDateTime endTime = getDateTimeInput("Дата и время окончания (dd.MM.yyyy HH:mm)");

            System.out.print("Место проведения: ");
            String location = scanner.nextLine();

            System.out.print("Описание: ");
            String description = scanner.nextLine();

            System.out.print("Введите участников через запятую: ");
            String participantsInput = scanner.nextLine();
            List<String> participants = Arrays.asList(participantsInput.split("\\s*,\\s*"));

            return new MeetingEvent(title, startTime, endTime, location, description, participants);
        } catch (Exception e) {
            System.out.println("❌ Ошибка при создании встречи: " + e.getMessage());
            return null;
        }
    }

    private Event createReminderEvent() {
        try {
            System.out.print("Название напоминания: ");
            String title = scanner.nextLine();

            LocalDateTime startTime = getDateTimeInput("Дата и время напоминания (dd.MM.yyyy HH:mm)");
            LocalDateTime endTime = startTime.plusMinutes(30); // По умолчанию 30 минут

            System.out.print("Описание: ");
            String description = scanner.nextLine();

            System.out.print("За сколько минут напомнить (по умолчанию 15): ");
            String minutesInput = scanner.nextLine();
            int reminderMinutes = 15;
            if (!minutesInput.isEmpty()) {
                try {
                    reminderMinutes = Integer.parseInt(minutesInput);
                } catch (NumberFormatException e) {
                    System.out.println("⚠️  Неверный формат, используется значение по умолчанию (15 минут)");
                }
            }

            return new ReminderEvent(title, startTime, endTime, "", description, reminderMinutes);
        } catch (Exception e) {
            System.out.println("❌ Ошибка при создании напоминания: " + e.getMessage());
            return null;
        }
    }

    private Event askForRecurring(Event event) {
        System.out.print("Сделать событие повторяющимся? (y/n): ");
        String answer = scanner.nextLine().toLowerCase();

        if (answer.equals("y") || answer.equals("yes") || answer.equals("д") || answer.equals("да")) {
            try {
                System.out.print("Интервал повторения (дней): ");
                int interval = getIntInput();

                System.out.print("Дата окончания повторения (dd.MM.yyyy): ");
                String endDateStr = scanner.nextLine();
                LocalDate endDate = LocalDate.parse(endDateStr, DateTimeFormatter.ofPattern("dd.MM.yyyy"));

                return new RecurringEventDecorator(event, interval, endDate);
            } catch (Exception e) {
                System.out.println("❌ Ошибка при настройке повторения: " + e.getMessage());
            }
        }
        return event;
    }

    private Event askForNotification(Event event) {
        System.out.print("Добавить уведомление? (y/n): ");
        String answer = scanner.nextLine().toLowerCase();

        if (answer.equals("y") || answer.equals("yes") || answer.equals("д") || answer.equals("да")) {
            try {
                System.out.print("Тип уведомления (email/push/sms): ");
                String notificationType = scanner.nextLine();
                if (notificationType.isEmpty()) {
                    notificationType = "email";
                }

                System.out.print("За сколько минут уведомить (по умолчанию 30): ");
                String minutesInput = scanner.nextLine();
                int minutesBefore = 30;
                if (!minutesInput.isEmpty()) {
                    try {
                        minutesBefore = Integer.parseInt(minutesInput);
                    } catch (NumberFormatException e) {
                        System.out.println("⚠️  Неверный формат, используется значение по умолчанию (30 минут)");
                    }
                }

                return new NotificationDecorator(event, notificationType, minutesBefore);
            } catch (Exception e) {
                System.out.println("❌ Ошибка при настройке уведомления: " + e.getMessage());
            }
        }
        return event;
    }

    private void viewCalendar() {
        System.out.println("\n📅 ПРОСМОТР КАЛЕНДАРЯ");
        System.out.println("-".repeat(30));
        System.out.println("1. Простой вид");
        System.out.println("2. Детальный вид");
        System.out.print("Выберите вид: ");

        int choice = getIntInput();
        switch (choice) {
            case 1:
                calendar.displayCalendar();
                break;
            case 2:
                calendar.displayDetailedCalendar();
                break;
            default:
                System.out.println("❌ Неверный выбор.");
        }
    }

    private void checkNotifications() {
        System.out.println("\n🔔 ПРОВЕРКА УВЕДОМЛЕНИЙ");
        System.out.println("-".repeat(30));
        calendar.checkNotifications();
        System.out.println("✅ Проверка уведомлений завершена.");
    }

    private void configureSettings() {
        System.out.println("\n⚙️  НАСТРОЙКИ");
        System.out.println("-".repeat(30));
        System.out.println("1. Стратегия проверки конфликтов");
        System.out.println("2. Стратегия временных интервалов");
        System.out.println("3. Добавить группу событий");
        System.out.print("Выберите настройку: ");

        int choice = getIntInput();
        switch (choice) {
            case 1:
                configureConflictStrategy();
                break;
            case 2:
                configureTimeIntervalStrategy();
                break;
            case 3:
                addEventGroup();
                break;
            default:
                System.out.println("❌ Неверный выбор.");
        }
    }

    private void configureConflictStrategy() {
        System.out.println("Выберите стратегию проверки конфликтов:");
        System.out.println("1. Строгая (точное пересечение)");
        System.out.println("2. Мягкая (с 15-минутным буфером)");
        System.out.print("Ваш выбор: ");

        int choice = getIntInput();
        switch (choice) {
            case 1:
                calendar.setConflictStrategy(new StrictConflictStrategy());
                System.out.println("✅ Установлена строгая стратегия проверки конфликтов.");
                break;
            case 2:
                calendar.setConflictStrategy(new SoftConflictStrategy());
                System.out.println("✅ Установлена мягкая стратегия проверки конфликтов.");
                break;
            default:
                System.out.println("❌ Неверный выбор.");
        }
    }

    private void configureTimeIntervalStrategy() {
        System.out.println("Выберите стратегию временных интервалов:");
        System.out.println("1. Фиксированный интервал");
        System.out.print("Ваш выбор: ");

        int choice = getIntInput();
        switch (choice) {
            case 1:
                calendar.setTimeIntervalStrategy(new FixedIntervalStrategy());
                System.out.println("✅ Установлена стратегия фиксированного интервала.");
                break;
            default:
                System.out.println("❌ Неверный выбор.");
        }
    }

    private void addEventGroup() {
        System.out.print("Введите название новой группы: ");
        String groupName = scanner.nextLine();
        calendar.addEventGroup(groupName);
        System.out.println("✅ Группа '" + groupName + "' добавлена.");
    }


    private void saveData() {
        try {
            calendar.saveEvents();
            //информация о местоположении файла
            String currentDir = System.getProperty("user.dir");
            System.out.println("✅ Данные успешно сохранены!");
            System.out.println("📂 Файл сохранен в: " + currentDir + "/student_calendar.json");
        } catch (Exception e) {
            System.out.println("❌ Ошибка при сохранении данных: " + e.getMessage());
        }
    }

    private void addDemoEvents() {
        System.out.println("\n🎯 ДОБАВЛЕНИЕ ДЕМО-СОБЫТИЙ");
        System.out.println("-".repeat(30));

        try {
            // Создаем демонстрационные события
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

            System.out.println("✅ Демонстрационные события добавлены.");
        } catch (Exception e) {
            System.out.println("❌ Ошибка при добавлении демонстрационных событий: " + e.getMessage());
        }
    }

    // Вспомогательные методы
    private int getIntInput() {
        try {
            String input = scanner.nextLine();
            return Integer.parseInt(input);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private LocalDateTime getDateTimeInput(String prompt) {
        while (true) {
            try {
                System.out.print(prompt + ": ");
                String input = scanner.nextLine();
                return LocalDateTime.parse(input, DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"));
            } catch (DateTimeParseException e) {
                System.out.println("❌ Неверный формат даты. Используйте dd.MM.yyyy HH:mm");
            }
        }
    }

    public static void main(String[] args) {
        new InteractiveStudentPlanner().run();
    }
}