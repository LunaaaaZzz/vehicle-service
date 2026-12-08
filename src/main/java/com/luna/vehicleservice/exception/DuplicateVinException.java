package com.luna.vehicleservice.exception;

/** Thrown when creating a vehicle whose VIN already exists. Mapped to 409. */
public class DuplicateVinException extends RuntimeException {
    public DuplicateVinException(String vin) {
        super("Vehicle with VIN '" + vin + "' already exists");
    }
}