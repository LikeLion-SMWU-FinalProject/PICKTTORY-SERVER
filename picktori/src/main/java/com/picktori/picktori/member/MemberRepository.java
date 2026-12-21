package com.picktori.picktori.member;

import org.springframework.data.jpa.repository.JpaRepository;

public interface MemberRepository extends JpaRepository<Member, Long> {
    java.util.List<Member> findAllByRoomIdOrderByIdAsc(Long roomId);

    boolean existsByRoomIdAndNickname(Long roomId, String nickname);

    long countByRoomId(Long roomId);

    java.util.Optional<Member> findByRoomIdAndNickname(Long roomId, String nickname);
}
