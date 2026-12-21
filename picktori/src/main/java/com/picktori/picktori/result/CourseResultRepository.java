package com.picktori.picktori.result;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.*;

public interface CourseResultRepository extends JpaRepository<CourseResult, Long> {
    Optional<CourseResult> findByCourseId(Long courseId);
}
