package com.picktori.picktori.pick;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record PickingStartRequest(@NotNull @Valid List<@NotNull CourseMethod> courseMethods) {
    public record CourseMethod(@NotNull Long courseId, @NotNull String method) {
    }
}
