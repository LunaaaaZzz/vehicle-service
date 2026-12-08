package com.luna.vehicleservice.exception;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.List;

/**
 * JSON body returned for every error. {@code errors} lists per-field problems and is omitted when empty.
 */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        List<FieldViolation> errors
) {
    public record FieldViolation(String field, String message) {
    }
}