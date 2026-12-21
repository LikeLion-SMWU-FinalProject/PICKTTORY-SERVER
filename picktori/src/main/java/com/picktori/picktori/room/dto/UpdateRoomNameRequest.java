package com.picktori.picktori.room.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateRoomNameRequest(
        @NotBlank(message = "약속 이름은 공백만으로 입력할 수 없으며, 1~20자여야 합니다.") @Size(max = 20, message = "약속 이름은 공백만으로 입력할 수 없으며, 1~20자여야 합니다.") String name) {
}
