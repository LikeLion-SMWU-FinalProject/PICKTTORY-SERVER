package com.picktori.picktori.course.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RecommendationRequest(
        @NotBlank(message = "추천 한마디는 앞뒤 공백을 제외하고 1~40자로 입력해 주세요.")
        @Size(max = 40, message = "추천 한마디는 앞뒤 공백을 제외하고 1~40자로 입력해 주세요.")
        String recommendation
) {
}
