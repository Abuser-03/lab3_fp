package studentplanner.builder;

// Директор строителя
// Управляет процессом построения
import studentplanner.core.Event;

import java.time.LocalDateTime;
import java.util.Map;

public class EventDirector {
    public Event construct(EventBuilder builder, Map<String, Object> eventData) {
        builder.setTitle((String) eventData.get("title"))
                .setStartTime((LocalDateTime) eventData.get("startTime"))
                .setEndTime((LocalDateTime) eventData.get("endTime"))
                .setLocation((String) eventData.get("location"))
                .setDescription((String) eventData.get("description"));

        @SuppressWarnings("unchecked")
        Map<String, Object> additionalParams = (Map<String, Object>) eventData.get("additionalParams");
        if (additionalParams != null) {
            builder.setAdditionalParams(additionalParams);
        }

        return builder.build();
    }
}
