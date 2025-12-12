package studentplanner.core;

// Конкретное событие - встреча
// Работает со списком участников
import studentplanner.visitor.EventVisitor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class MeetingEvent extends BaseEvent {
    private List<String> participants;

    public MeetingEvent(String title, LocalDateTime startTime, LocalDateTime endTime,
                        String location, String description, List<String> participants) {
        super(title, startTime, endTime, location, description);
        this.participants = new ArrayList<>(participants);
    }

    public List<String> getParticipants() { return new ArrayList<>(participants); }

    @Override
    public void accept(EventVisitor visitor) {
        visitor.visit(this);
    }
}