package com.ideabridge.dto;

import com.ideabridge.entity.User;

/**
 * Safe user representation returned by authentication endpoints.
 * Intentionally excludes password hashes and internal credentials.
 */
public record UserResponse(
        Long id,
        String fullName,
        String email,
        String role
) {
    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole().name()
        );
    }
}
