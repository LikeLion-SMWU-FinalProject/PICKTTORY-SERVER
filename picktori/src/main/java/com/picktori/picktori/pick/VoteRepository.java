package com.picktori.picktori.pick;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.*;

public interface VoteRepository extends JpaRepository<Vote, Long> {
    @org.springframework.data.jpa.repository.Query("""
            select distinct v.member.id from Vote v
            where v.member.room.id = :roomId and v.course.room.id = :roomId
            """)
    List<Long> submittedIds(Long roomId);

    List<Vote> findAllByCourseRoomId(Long roomId);

    List<Vote> findAllByMemberId(Long id);

    long countByPlaceId(Long id);

    void deleteAllByMemberId(Long id);
}
