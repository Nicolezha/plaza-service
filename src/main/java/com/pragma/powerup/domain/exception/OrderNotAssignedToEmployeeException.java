package com.pragma.powerup.domain.exception;

public class OrderNotAssignedToEmployeeException extends RuntimeException {
    public OrderNotAssignedToEmployeeException(String message) {
        super(message);
    }
}
