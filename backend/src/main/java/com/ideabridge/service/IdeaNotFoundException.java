package com.ideabridge.service;

public class IdeaNotFoundException extends RuntimeException {

    public IdeaNotFoundException(String message) {
        super(message);
    }
}
