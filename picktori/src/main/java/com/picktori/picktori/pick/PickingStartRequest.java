package com.picktori.picktori.pick;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record PickingStartRequest(@NotNull @Valid List<CourseMethod> courseMethods) {
    public record CourseMethod(Long courseId, String method) {
    }
}
