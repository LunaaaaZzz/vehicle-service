package com.luna.vehicleservice.exception;

/** Thrown when no vehicle exists for a VIN. Mapped to 404. */
public class VehicleNotFoundException extends RuntimeException {
    public VehicleNotFoundException(String vin) {
        super("Vehicle with VIN '" + vin + "' not found");
    }
}