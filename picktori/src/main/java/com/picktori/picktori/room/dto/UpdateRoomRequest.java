package com.picktori.picktori.room.dto;

import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record UpdateRoomRequest(
        @Size(min = 1, max = 20) String name,
        LocalDate meetingDate,
        @Size(min = 1, max = 20) String region
) {}
