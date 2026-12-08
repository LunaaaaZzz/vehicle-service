package com.luna.vehicleservice.dto;

import com.luna.vehicleservice.model.Vehicle;

import java.math.BigDecimal;

/**
 * Response body representing a stored vehicle, including its system-assigned {@code id}.
 */
public record VehicleResponse(
        Long id,
        String vin,
        String manufacturerName,
        String description,
        Integer horsePower,
        String modelName,
        Integer modelYear,
        BigDecimal purchasePrice,
        String fuelType
) {
    // Convert a database entity into the JSON response
    public static VehicleResponse from(Vehicle v) {
        return new VehicleResponse(
                v.getId(),
                v.getVin(),
                v.getManufacturerName(),
                v.getDescription(),
                v.getHorsePower(),
                v.getModelName(),
                v.getModelYear(),
                v.getPurchasePrice(),
                v.getFuelType()
        );
    }
}