package com.plantguard.common.response;

import java.util.Map;

/**
 * Structured error details included in failed {@link ApiResponse} payloads.
 */
public record ApiError(
    String code,
    String message,
    Map<String, String> fieldErrors,
    String path
) {
}
