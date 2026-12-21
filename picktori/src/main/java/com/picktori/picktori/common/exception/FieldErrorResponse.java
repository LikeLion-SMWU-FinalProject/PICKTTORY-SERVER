package com.picktori.picktori.common.exception;

public record FieldErrorResponse(
        String field,
        String message
) {
}