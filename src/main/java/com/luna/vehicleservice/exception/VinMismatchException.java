package com.luna.vehicleservice.exception;

/** Thrown when the VIN in a PUT body differs from the VIN in the URL. Mapped to 422. */
public class VinMismatchException extends RuntimeException {
    public VinMismatchException(String pathVin, String bodyVin) {
        super("VIN in request body '" + bodyVin + "' does not match VIN in URL '" + pathVin + "'");
    }
}