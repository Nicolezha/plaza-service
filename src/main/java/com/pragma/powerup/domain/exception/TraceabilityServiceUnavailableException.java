package com.pragma.powerup.domain.exception;

public class TraceabilityServiceUnavailableException extends RuntimeException {
    public TraceabilityServiceUnavailableException(String message) {
        super(message);
    }
}
