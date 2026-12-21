package com.picktori.picktori.course.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PlaceAddRequest(
        @NotBlank
        String kakaoPlaceId,

        @NotBlank
        @Size(max = 40)
        String recommendation
) {
}
