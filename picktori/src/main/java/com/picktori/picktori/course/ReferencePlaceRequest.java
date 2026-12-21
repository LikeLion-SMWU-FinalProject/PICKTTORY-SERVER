package com.picktori.picktori.course;

import jakarta.validation.constraints.NotBlank;

public record ReferencePlaceRequest(@NotBlank(message = "기준 장소를 선택해 주세요.") String kakaoPlaceId) {
}
