package com.picktori.picktori.pick;

import com.picktori.picktori.course.Place;
import com.picktori.picktori.course.Course;
import com.picktori.picktori.member.Member;
import jakarta.persistence.*;
import lombok.Getter;

import java.time.Instant;

@Entity
@Getter
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"member_id", "place_id"}))
public class Vote {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    private Member member;
    @ManyToOne(optional = false)
    private Place place;
    @ManyToOne(optional = false)
    private Course course;
    private Instant createdAt;

    protected Vote() {
    }

    public Vote(Member m, Place p) {
        member = m;
        place = p;
        course = p.getCourse();
        createdAt = Instant.now();
    }
}
