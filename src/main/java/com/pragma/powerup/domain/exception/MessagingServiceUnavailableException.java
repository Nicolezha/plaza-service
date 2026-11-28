package com.pragma.powerup.domain.exception;

public class MessagingServiceUnavailableException extends RuntimeException {
    public MessagingServiceUnavailableException(String message) {
        super(message);
    }
}
