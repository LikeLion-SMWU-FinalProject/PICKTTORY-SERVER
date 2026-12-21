package com.picktori.picktori.pick;

import com.picktori.picktori.room.RoomStatus;

import java.time.Instant;

public record VoteSubmitResponse(Long roomId, RoomStatus status, boolean submitted, Instant submittedAt,
                                 int submittedCount, int participantCount) {
}
