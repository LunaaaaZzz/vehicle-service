package com.luna.vehicleservice.exception;

public class VehicleNotFoundException extends RuntimeException {
    public VehicleNotFoundException(String vin) {
        super("Vehicle with VIN '" + vin + "' not found");
    }
}