package com.ideabridge.dto;

import com.ideabridge.entity.User;
import java.time.Instant;

/**
 * Administrator user management row.
 * Never exposes password hashes or sensitive credentials.
 */
public record AdminUserResponse(
        Long id,
        String fullName,
        String email,
        String role,
        String accountStatus,
        String blockedReason,
        Instant blockedAt,
        long ideasSubmittedCount,
        long evaluationsSubmittedCount,
        Instant createdAt
) {
    public static AdminUserResponse from(User user, long ideasSubmittedCount, long evaluationsSubmittedCount) {
        return new AdminUserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole().name(),
                user.getAccountStatus().name(),
                user.getBlockedReason(),
                user.getBlockedAt(),
                ideasSubmittedCount,
                evaluationsSubmittedCount,
                user.getCreatedAt()
        );
    }
}
