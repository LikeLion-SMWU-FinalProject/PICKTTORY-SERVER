package com.picktori.picktori.exception;

public record FieldErrorResponse(
        String field,
        String message
) {
}