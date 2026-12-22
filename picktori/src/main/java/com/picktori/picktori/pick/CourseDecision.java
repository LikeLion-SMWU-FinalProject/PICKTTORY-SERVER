package com.picktori.picktori.pick;

import com.picktori.picktori.course.Course;
import com.picktori.picktori.room.Room;
import jakarta.persistence.*;
import lombok.Getter;

@Entity
@Getter
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"room_id", "course_id"}))
public class CourseDecision {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    private Room room;
    @ManyToOne(optional = false)
    private Course course;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Method method;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Progress progress;

    protected CourseDecision() {
    }

    public CourseDecision(Room room, Course course, Method method, Progress progress) {
        this.room = room;
        this.course = course;
        this.method = method;
        this.progress = progress;
    }

    public void confirm() {
        progress = Progress.CONFIRMED;
    }

    public enum Method {VOTE, ROULETTE, AUTO}

    public enum Progress {VOTING, WAITING, CONFIRMED, FINALIZING}
}
