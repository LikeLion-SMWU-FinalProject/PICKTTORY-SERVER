package com.picktori.picktori.member;

import org.springframework.data.jpa.repository.JpaRepository;

public interface MemberSessionRepository extends JpaRepository<MemberSession, Long> {
    java.util.Optional<MemberSession> findByTokenHash(String tokenHash);
}
