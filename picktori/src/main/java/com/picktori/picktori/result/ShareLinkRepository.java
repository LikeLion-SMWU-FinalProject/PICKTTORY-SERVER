package com.picktori.picktori.result;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.*;

public interface ShareLinkRepository extends JpaRepository<ShareLink, Long> {
    Optional<ShareLink> findByRoomId(Long roomId);
}
