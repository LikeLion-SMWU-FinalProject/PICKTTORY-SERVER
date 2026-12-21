package com.picktori.picktori.room.dto;

import com.picktori.picktori.room.Room;
import com.picktori.picktori.room.RoomStatus;

public record InvitationResponse(Long roomId, String name, java.time.LocalDate meetingDate, String region,
                                 RoomStatus status, long memberCount, int maxMembers, boolean canJoin,
                                 String joinRestrictionReason) {
    public static InvitationResponse of(Room room, long count) {
        String reason = null;
        if (room.getStatus() != RoomStatus.COLLECTING)
            reason = room.getStatus() == RoomStatus.COMPLETED ? "ROOM_COMPLETED" : "PICKING_STARTED";
        else if (count >= 6) reason = "ROOM_FULL";
        return new InvitationResponse(room.getId(), room.getName(), room.getMeetingDate(), room.getRegion(), room.getStatus(), count, 6, reason == null, reason);
    }
}
