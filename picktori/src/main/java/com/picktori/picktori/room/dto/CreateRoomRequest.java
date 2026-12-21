package com.picktori.picktori.room.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreateRoomRequest(
        @NotBlank(message = "약속 이름은 필수입니다.")
        @Size(max = 20, message = "약속 이름은 20자 이하여야 합니다.")
        String name,

        @NotBlank(message = "닉네임은 필수입니다.")
        @Size(max = 10, message = "닉네임은 10자 이하여야 합니다.")
        String nickname,

        @NotBlank(message = "비밀번호는 필수입니다.")
        @Pattern(regexp = "[0-9]{4}", message = "비밀번호는 숫자 4자리로 입력해 주세요.")
        String password,

        LocalDate meetingDate,

        @Size(min = 1, max = 20, message = "지역은 1~20자로 입력해 주세요.")
        String region
) {
}
