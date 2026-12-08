package com.luna.vehicleservice.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import tools.jackson.databind.exc.MismatchedInputException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Translates exceptions from any controller into an HTTP status and an {@link ApiError} JSON body.
 * <ul>
 *   <li>404 – {@link VehicleNotFoundException}</li>
 *   <li>409 – {@link DuplicateVinException}</li>
 *   <li>422 – validation failures, wrong field types, {@link VinMismatchException}</li>
 *   <li>400 – body cannot be read as a vehicle</li>
 *   <li>500 – unexpected errors (logged, details not exposed)</li>
 * </ul>
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // 404: no vehicle with that VIN
    @ExceptionHandler(VehicleNotFoundException.class)
    public ResponseEntity<ApiError> handleNotFound(VehicleNotFoundException ex, HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage(), request, List.of());
    }

    // 409: a vehicle with that VIN already exists
    @ExceptionHandler(DuplicateVinException.class)
    public ResponseEntity<ApiError> handleDuplicate(DuplicateVinException ex, HttpServletRequest request) {
        return build(HttpStatus.CONFLICT, ex.getMessage(), request, List.of());
    }

    // 422: VIN in the PUT body does not match the VIN in the URL
    @ExceptionHandler(VinMismatchException.class)
    public ResponseEntity<ApiError> handleVinMismatch(VinMismatchException ex, HttpServletRequest request) {
        List<ApiError.FieldViolation> errors = List.of(new ApiError.FieldViolation("vin", ex.getMessage()));
        return build(HttpStatus.UNPROCESSABLE_CONTENT, "Validation failed", request, errors);
    }

    // 422: the JSON was read, but @Valid rules failed
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        List<ApiError.FieldViolation> errors = new ArrayList<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            errors.add(new ApiError.FieldViolation(fieldError.getField(), fieldError.getDefaultMessage()));
        }
        errors.sort(Comparator.comparing(ApiError.FieldViolation::field));
        return build(HttpStatus.UNPROCESSABLE_CONTENT, "Validation failed", request, errors);
    }

    // 400 or 422: Jackson could not turn the body into a VehicleRequest
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleNotReadable(HttpMessageNotReadableException ex, HttpServletRequest request) {
        // Valid JSON, but one field has the wrong type
        if (ex.getCause() instanceof MismatchedInputException mismatch && !mismatch.getPath().isEmpty()) {
            String field = mismatch.getPath().get(0).getPropertyName();
            List<ApiError.FieldViolation> errors =
                    List.of(new ApiError.FieldViolation(field, "has an invalid value or type"));
            return build(HttpStatus.UNPROCESSABLE_CONTENT, "Validation failed", request, errors);
        }
        // Not readable as a vehicle at all
        return build(HttpStatus.BAD_REQUEST, "Request body is not valid JSON for a vehicle", request, List.of());
    }

    // Everything else
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleOther(Exception ex, HttpServletRequest request) {
        // Spring's own errors already know their status: keep it
        if (ex instanceof ErrorResponse errorResponse) {
            HttpStatus status = HttpStatus.valueOf(errorResponse.getStatusCode().value());
            return build(status, ex.getMessage(), request, List.of());
        }
        // A real bug: log it, and don't show internal details to the client
        log.error("Unexpected error", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected server error", request, List.of());
    }

    // Builds the response: status + ApiError body
    private ResponseEntity<ApiError> build(HttpStatus status, String message,
                                           HttpServletRequest request, List<ApiError.FieldViolation> errors) {
        ApiError body = new ApiError(
                Instant.now(),
                status.value(),
                status.getReasonPhrase(),
                message,
                request.getRequestURI(),
                errors);
        return ResponseEntity.status(status).body(body);
    }
}