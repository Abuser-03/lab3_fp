package studentplanner.persistence;

import studentplanner.core.Event;
import studentplanner.serialization.JsonEventSerializer;

import java.util.List;

/**
 * СИНГЛТОН ДЛЯ УПРАВЛЕНИЯ ХРАНИЛИЩЕМ
 * Паттерн: СИНГЛТОН
 * Обеспечивает единственную точку доступа к системе хранения
 */
public class StorageManager {
    private static StorageManager instance;
    private FileManager fileManager;

    private StorageManager() {
        // Используем JSON сериализатор по умолчанию
        this.fileManager = new FileManager(new JsonEventSerializer(), "student_calendar");
    }

    public static StorageManager getInstance() {
        if (instance == null) {
            instance = new StorageManager();
        }
        return instance;
    }

    /**
     * Сохраняет события
     */
    public void saveEvents(List<Event> events) {
        fileManager.saveEvents(events);
    }

    /**
     * Загружает события
     */
    public List<Event> loadEvents() {
        return fileManager.loadEvents();
    }

    /**
     * Проверяет, есть ли сохраненные данные
     */
    public boolean hasSavedData() {
        return fileManager.fileExists();
    }
}