package com.picktori.picktori.common.exception;

import java.util.List;

public record ErrorResponse(
        String code,
        String message,
        List<FieldErrorResponse> errors
) {
}