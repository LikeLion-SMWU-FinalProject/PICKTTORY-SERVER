package com.picktori.picktori.course;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CourseRepository extends JpaRepository<Course, Long> {
    List<Course> findAllByRoomIdOrderByIdAsc(Long roomId);

    long countByRoomId(Long roomId);

    boolean existsByRoomIdAndName(Long roomId, String name);

    boolean existsByRoomIdAndNameAndIdNot(Long roomId, String name, Long id);
}
