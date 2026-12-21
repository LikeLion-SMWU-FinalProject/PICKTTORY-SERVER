package com.picktori.picktori.course.dto;

import jakarta.validation.constraints.NotBlank;

public record PlaceRequest(
        @NotBlank
        String name,

        String address
) {
}
