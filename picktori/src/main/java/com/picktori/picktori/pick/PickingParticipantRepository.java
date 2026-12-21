package com.picktori.picktori.pick;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.*;

public interface PickingParticipantRepository extends JpaRepository<PickingParticipant, Long> {
    boolean existsByRoomIdAndMemberId(Long roomId, Long memberId);

    List<PickingParticipant> findAllByRoomId(Long roomId);
}
