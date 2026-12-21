package com.picktori.picktori.room.dto;

import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record UpdateRoomRequest(
        LocalDate meetingDate,
        @Size(min = 1, max = 20) String region
) {
}
