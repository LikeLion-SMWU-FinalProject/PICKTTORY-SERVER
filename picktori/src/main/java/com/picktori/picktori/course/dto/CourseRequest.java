package com.picktori.picktori.course.dto;

import com.picktori.picktori.course.CourseType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CourseRequest(
        @NotBlank(message = "코스 이름은 공백만으로 입력할 수 없으며, 1~10자여야 합니다.")
        @Size(max = 10)
        String name,

        @NotNull(message = "유효한 코스 종류를 선택해 주세요.")
        CourseType type
) {
}
