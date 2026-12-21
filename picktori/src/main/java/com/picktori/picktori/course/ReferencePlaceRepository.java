package com.picktori.picktori.course;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.*;

public interface ReferencePlaceRepository extends JpaRepository<ReferencePlace, Long> {
    Optional<ReferencePlace> findByRoomId(Long roomId);
}
