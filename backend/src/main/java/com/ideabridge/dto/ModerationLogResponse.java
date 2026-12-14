package com.ideabridge.dto;

import com.ideabridge.entity.ModerationLog;
import java.time.Instant;

/**
 * Immutable moderation audit log entry returned by admin endpoints.
 */
public record ModerationLogResponse(
        Long id,
        String actionType,
        String targetType,
        Long targetId,
        Long adminId,
        String adminName,
        String previousStatus,
        String newStatus,
        String reason,
        Instant createdAt
) {
    public static ModerationLogResponse from(ModerationLog log) {
        return new ModerationLogResponse(
                log.getId(),
                log.getActionType().name(),
                log.getTargetType().name(),
                log.getTargetId(),
                log.getAdmin() != null ? log.getAdmin().getId() : null,
                log.getAdmin() != null ? log.getAdmin().getFullName() : "Administrator",
                log.getPreviousStatus(),
                log.getNewStatus(),
                log.getReason(),
                log.getCreatedAt()
        );
    }
}
