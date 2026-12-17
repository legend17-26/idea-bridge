package com.ideabridge.dto;

import com.ideabridge.entity.Idea;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Strictly anonymous representation of an Idea, enriched with aggregate numerical
 * evaluation metrics (averageWeightedScore and evaluationCount).
 * Intentionally excludes submitter user ID, full name, email, and written feedback.
 */
public record IdeaResponse(
        Long id,
        String title,
        String description,
        String problemStatement,
        String proposedSolution,
        String category,
        String expectedImpact,
        BigDecimal averageWeightedScore,
        long evaluationCount,
        BigDecimal averageStarRating,
        long starRatingCount,
        String moderationStatus,
        Instant createdAt,
        Instant updatedAt
) {
    public static IdeaResponse from(Idea idea) {
        return from(idea, null, 0L, null, 0L);
    }

    public static IdeaResponse from(Idea idea, BigDecimal averageWeightedScore, long evaluationCount) {
        return from(idea, averageWeightedScore, evaluationCount, null, 0L);
    }

    public static IdeaResponse from(
            Idea idea,
            BigDecimal averageWeightedScore,
            long evaluationCount,
            BigDecimal averageStarRating,
            long starRatingCount
    ) {
        return new IdeaResponse(
                idea.getId(),
                idea.getTitle(),
                idea.getDescription(),
                idea.getProblemStatement(),
                idea.getProposedSolution(),
                idea.getCategory(),
                idea.getExpectedImpact(),
                evaluationCount > 0 ? averageWeightedScore : null,
                evaluationCount,
                starRatingCount > 0 ? averageStarRating : null,
                starRatingCount,
                idea.getModerationStatus() != null ? idea.getModerationStatus().name() : "VISIBLE",
                idea.getCreatedAt(),
                idea.getUpdatedAt()
        );
    }
}
