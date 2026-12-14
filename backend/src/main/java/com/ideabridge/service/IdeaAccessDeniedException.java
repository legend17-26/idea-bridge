package com.ideabridge.service;

public class IdeaAccessDeniedException extends RuntimeException {

    public IdeaAccessDeniedException(String message) {
        super(message);
    }
}
