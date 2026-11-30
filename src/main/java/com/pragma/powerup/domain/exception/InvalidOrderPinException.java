package com.pragma.powerup.domain.exception;

public class InvalidOrderPinException extends RuntimeException {
    public InvalidOrderPinException(String message) {
        super(message);
    }
}
