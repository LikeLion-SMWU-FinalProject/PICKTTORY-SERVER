package com.picktori.picktori.result;

import com.picktori.picktori.course.*;
import jakarta.persistence.*;
import lombok.Getter;

import java.util.*;

@Entity
@Getter
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"course_id"}))
public class CourseResult {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    private Course course;
    @ManyToOne(optional = false)
    private Place selectedPlace;
    @Enumerated(EnumType.STRING)
    private DecisionMethod decisionMethod;
    @Column(nullable = false)
    private String confirmationReason;
    @ElementCollection
    private List<Long> rouletteCandidatePlaceIds = new ArrayList<>();

    protected CourseResult() {
    }

    public CourseResult(Course c, Place p, DecisionMethod m, String reason) {
        course = c;
        selectedPlace = p;
        decisionMethod = m;
        confirmationReason = reason;
    }

    public CourseResult candidates(List<Long> ids) {
        rouletteCandidatePlaceIds = ids;
        return this;
    }

    public enum DecisionMethod {VOTE, ROULETTE, AUTO}
}
