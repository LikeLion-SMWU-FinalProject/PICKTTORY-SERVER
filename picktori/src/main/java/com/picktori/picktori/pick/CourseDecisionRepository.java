package com.picktori.picktori.pick;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.*;

public interface CourseDecisionRepository extends JpaRepository<CourseDecision, Long> {
    List<CourseDecision> findAllByRoomId(Long roomId);

    Optional<CourseDecision> findByRoomIdAndCourseId(Long roomId, Long courseId);
}
