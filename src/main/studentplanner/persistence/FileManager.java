package studentplanner.persistence;

import studentplanner.core.Event;
import studentplanner.serialization.EventSerializer;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

/**
 * ФАСАД ДЛЯ РАБОТЫ С ФАЙЛАМИ
 * Паттерн: ФАСАД
 * Упрощает работу с файловой системой и сериализацией
 */
public class FileManager {
    private EventSerializer serializer;
    private String fileName;

    public FileManager(EventSerializer serializer, String fileName) {
        this.serializer = serializer;
        this.fileName = fileName + serializer.getFileExtension();
    }

    /**
     * Сохраняет события в файл
     */
    public void saveEvents(List<Event> events) {
        try {
            String data = serializer.serialize(events);
            Path path = Paths.get(fileName);
            Files.write(path, data.getBytes());
            System.out.println("💾 Данные сохранены в файл: " + fileName);
        } catch (IOException e) {
            System.err.println("❌ Ошибка при сохранении файла: " + e.getMessage());
        }
    }

    /**
     * Загружает события из файла
     */
    public List<Event> loadEvents() {
        try {
            Path path = Paths.get(fileName);
            if (Files.exists(path)) {
                String data = new String(Files.readAllBytes(path));
                List<Event> events = serializer.deserialize(data);
                System.out.println("📂 Данные загружены из файла: " + fileName);
                return events;
            } else {
                System.out.println("📝 Новый файл будет создан: " + fileName);
                return new java.util.ArrayList<>();
            }
        } catch (IOException e) {
            System.err.println("❌ Ошибка при загрузке файла: " + e.getMessage());
            return new java.util.ArrayList<>();
        }
    }

    /**
     * Проверяет существование файла
     */
    public boolean fileExists() {
        return Files.exists(Paths.get(fileName));
    }
}
