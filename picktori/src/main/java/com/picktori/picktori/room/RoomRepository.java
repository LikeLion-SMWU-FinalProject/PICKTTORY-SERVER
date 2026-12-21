package com.picktori.picktori.room;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RoomRepository extends JpaRepository<Room, Long> {
    java.util.Optional<Room> findByInviteCode(String inviteCode);
}
