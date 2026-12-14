package com.plantguard.common.response;

import java.time.Instant;
import java.util.Map;

/**
 * Standard API response wrapper for all REST endpoints.
 */
public record ApiResponse<T>(
    boolean success,
    String message,
    T data,
    ApiError error,
    Instant timestamp
) {

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, "Success", data, null, Instant.now());
    }

    public static <T> ApiResponse<T> ok(String message, T data) {
        return new ApiResponse<>(true, message, data, null, Instant.now());
    }

    public static <T> ApiResponse<T> error(String code, String message, String path) {
        return error(code, message, Map.of(), path);
    }

    public static <T> ApiResponse<T> error(
        String code,
        String message,
        Map<String, String> fieldErrors,
        String path
    ) {
        ApiError apiError = new ApiError(code, message, fieldErrors == null ? Map.of() : fieldErrors, path);
        return new ApiResponse<>(false, message, null, apiError, Instant.now());
    }
}
