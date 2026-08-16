package com.badminton.shop.common.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/**
 * Phần "error" trong envelope, khớp docs/API.md:
 * { "code": "VALIDATION_ERROR", "message": "...", "details": [{ "field": "...", "message": "..." }] }
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorBody(
        String code,
        String message,
        List<FieldError> details
) {
    public record FieldError(String field, String message) {}

    public static ErrorBody of(String code, String message) {
        return new ErrorBody(code, message, null);
    }

    public static ErrorBody of(String code, String message, List<FieldError> details) {
        return new ErrorBody(code, message, details);
    }
}
