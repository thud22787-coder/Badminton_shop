package com.badminton.shop.common.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;

/**
 * Envelope thống nhất cho MỌI response, khớp với docs/API.md:
 * { "success": true, "data": {...}, "error": null, "timestamp": "..." }
 */
@JsonInclude(JsonInclude.Include.ALWAYS)
public record ApiResponse<T>(
        boolean success,
        T data,
        ErrorBody error,
        Instant timestamp
) {

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, data, null, Instant.now());
    }

    public static <T> ApiResponse<T> ok() {
        return new ApiResponse<>(true, null, null, Instant.now());
    }

    public static ApiResponse<Object> error(ErrorBody error) {
        return new ApiResponse<>(false, null, error, Instant.now());
    }
}
