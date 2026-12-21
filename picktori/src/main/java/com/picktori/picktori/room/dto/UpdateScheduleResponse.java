package com.picktori.picktori.room.dto;

import com.picktori.picktori.room.RoomStatus;

import java.time.LocalDate;

public record UpdateScheduleResponse(Long roomId, String name, LocalDate meetingDate, String region,
                                     RoomStatus status) {
}
