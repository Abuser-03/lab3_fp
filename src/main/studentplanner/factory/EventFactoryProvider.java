package studentplanner.factory;

// Провайдер фабрик - реестр служб
// Централизованное управление фабриками
import java.util.HashMap;
import java.util.Map;

public class EventFactoryProvider {
    private static final Map<String, EventFactory> factories = new HashMap<>();

    static {
        factories.put("class", new ClassEventFactory());
        factories.put("meeting", new MeetingEventFactory());
        factories.put("reminder", new ReminderEventFactory());
    }

    public static EventFactory getFactory(String eventType) {
        return factories.get(eventType.toLowerCase());
    }

    public static void registerFactory(String eventType, EventFactory factory) {
        factories.put(eventType.toLowerCase(), factory);
    }
}
