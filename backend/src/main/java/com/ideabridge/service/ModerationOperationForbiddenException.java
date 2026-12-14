package com.ideabridge.service;

public class ModerationOperationForbiddenException extends RuntimeException {

    public ModerationOperationForbiddenException(String message) {
        super(message);
    }
}
