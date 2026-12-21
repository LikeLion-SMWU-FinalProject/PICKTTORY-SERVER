package com.picktori.picktori.room.dto;

import com.picktori.picktori.room.RoomStatus;

public record JoinRoomResponse(Long roomId, Long memberId, String nickname, String role, RoomStatus status,
                               String entryType) {
}
