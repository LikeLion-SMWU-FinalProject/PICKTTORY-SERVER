package com.picktori.picktori.room.dto;

import com.picktori.picktori.room.Room;
import com.picktori.picktori.room.RoomStatus;

import java.time.LocalDate;

public record CreateRoomResponse(
        Long roomId,
        String inviteCode,
        String name,
        LocalDate meetingDate,
        String region,
        RoomStatus status
) {

    public static CreateRoomResponse from(Room room) {
        return new CreateRoomResponse(
                room.getId(),
                room.getInviteCode(),
                room.getName(),
                room.getMeetingDate(),
                room.getRegion(),
                room.getStatus()
        );
    }
}