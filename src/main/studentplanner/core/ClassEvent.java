package studentplanner.core;

import studentplanner.visitor.EventVisitor;

import java.time.LocalDateTime;

// Конкретное событие - занятие
// Расширяет BaseEvent
public class ClassEvent extends BaseEvent {
    private String subject;
    private String teacher;

    public ClassEvent(String title, LocalDateTime startTime, LocalDateTime endTime,
                      String location, String description, String subject, String teacher) {
        super(title, startTime, endTime, location, description);
        this.subject = subject;
        this.teacher = teacher;
    }

    public String getSubject() { return subject; }
    public String getTeacher() { return teacher; }

    @Override
    public void accept(EventVisitor visitor) {
        visitor.visit(this);
    }
}
