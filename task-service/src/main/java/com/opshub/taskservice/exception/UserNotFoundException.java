package com.opshub.taskservice.exception;

public class UserNotFoundException extends RuntimeException {
    public UserNotFoundException(Long userId) {
        super("Assigned user not found in User Service with ID: " + userId);
    }
}
