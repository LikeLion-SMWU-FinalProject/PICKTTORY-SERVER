package com.picktori.picktori.pick;

import com.picktori.picktori.room.RoomStatus;

public record PickingCloseResponse(Long roomId, RoomStatus status, int submittedCount, int participantCount) {
}
