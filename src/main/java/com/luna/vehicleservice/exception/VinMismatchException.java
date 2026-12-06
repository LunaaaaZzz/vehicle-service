package com.luna.vehicleservice.exception;

public class VinMismatchException extends RuntimeException {
    public VinMismatchException(String pathVin, String bodyVin) {
        super("VIN in request body '" + bodyVin + "' does not match VIN in URL '" + pathVin + "'");
    }
}