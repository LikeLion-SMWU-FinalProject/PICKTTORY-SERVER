package com.picktori.picktori.course.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RenameCourseRequest(
        @NotBlank
        @Size(max = 10)
        String name
) {
}
