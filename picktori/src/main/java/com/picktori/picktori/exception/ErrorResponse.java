package com.picktori.picktori.exception;

import java.util.List;

public record ErrorResponse(
        String code,
        String message,
        List<FieldErrorResponse> errors
) {
}