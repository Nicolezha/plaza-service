package com.pragma.powerup.domain.exception;

public class OrderNotFromClientException extends RuntimeException {
    public OrderNotFromClientException(String message) {
        super(message);
    }
}
