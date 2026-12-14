package com.ideabridge.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record AuthResponse(
        String message,
        UserResponse user
) {
    public static AuthResponse ofMessage(String message) {
        return new AuthResponse(message, null);
    }
}
