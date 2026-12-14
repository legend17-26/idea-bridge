package com.ideabridge.dto;

import com.ideabridge.entity.Idea;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Administrator idea moderation row.
 * Preserves idea anonymity by excluding submitter identity fields.
 */
public record AdminIdeaResponse(
        Long id,
        String title,
        String category,
        String description,
        long evaluationCount,
        BigDecimal averageWeightedScore,
        String moderationStatus,
        String moderationReason,
        Instant moderatedAt,
        Instant createdAt
) {
    public static AdminIdeaResponse from(Idea idea, BigDecimal averageWeightedScore, long evaluationCount) {
        return new AdminIdeaResponse(
                idea.getId(),
                idea.getTitle(),
                idea.getCategory(),
                idea.getDescription(),
                evaluationCount,
                evaluationCount > 0 ? averageWeightedScore : null,
                idea.getModerationStatus().name(),
                idea.getModerationReason(),
                idea.getModeratedAt(),
                idea.getCreatedAt()
        );
    }
}
