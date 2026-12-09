package com.luna.vehicleservice.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/**
 * Request body for creating ({@code POST}) or replacing ({@code PUT}) a vehicle.
 * Validated with {@code @Valid}; violations are returned as {@code 422 Unprocessable Content}.
 * Has no {@code id}: identifiers are assigned by the system.
 */
public record VehicleRequest(

        @NotBlank(message = "vin is required")
        @Size(max = 64, message = "vin must be at most 64 characters")
        @Pattern(regexp = "\\s*[A-Za-z0-9-]*\\s*", message = "vin may only contain letters, digits and hyphens")
        String vin,

        @NotBlank(message = "manufacturerName is required")
        @Size(max = 255, message = "manufacturerName must be at most 255 characters")
        String manufacturerName,

        @Size(max = 1000, message = "description must be at most 1000 characters")
        String description,

        @NotNull(message = "horsePower is required")
        @Positive(message = "horsePower must be greater than 0")
        Integer horsePower,

        @NotBlank(message = "modelName is required")
        @Size(max = 255, message = "modelName must be at most 255 characters")
        String modelName,

        @NotNull(message = "modelYear is required")
        @Min(value = 1886, message = "modelYear must be 1886 or later")
        @Max(value = 2100, message = "modelYear must be 2100 or earlier")
        Integer modelYear,

        @NotNull(message = "purchasePrice is required")
        @DecimalMin(value = "0.00", message = "purchasePrice must not be negative")
        @Digits(integer = 10, fraction = 2, message = "purchasePrice must have at most 10 digits and 2 decimal places")
        BigDecimal purchasePrice,

        @NotBlank(message = "fuelType is required")
        @Size(max = 255, message = "fuelType must be at most 255 characters")
        String fuelType
) {
}