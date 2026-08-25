package com.erp.common.exception;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record ErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        List<Map<String, String>> validationErrors
) {
    public static ErrorResponse of(int status, String error, String message, String path) {
        return new ErrorResponse(Instant.now(), status, error, message, path, null);
    }

    public static ErrorResponse validation(String path, List<Map<String, String>> errors) {
        return new ErrorResponse(Instant.now(), 400, "VALIDATION_ERROR", "Validation failed", path, errors);
    }
}
