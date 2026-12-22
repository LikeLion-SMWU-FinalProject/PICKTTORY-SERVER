package com.picktori.picktori.room.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record JoinRoomRequest(
        @NotBlank @Size(max = 10) String nickname,
        @NotBlank @Pattern(regexp = "[0-9]{4}") String password
) {
}
