package com.ideabridge.dto;

import com.ideabridge.entity.Evaluation;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Owner-only anonymous evaluation and feedback item.
 * Excludes evaluator ID, full name, and email so evaluators remain anonymous even to the idea owner.
 */
public record IdeaOwnerFeedbackResponse(
        Long id,
        Integer originalityScore,
        Integer feasibilityScore,
        Integer usefulnessScore,
        Integer impactScore,
        BigDecimal weightedScore,
        String feedback,
        Instant createdAt
) {
    public static IdeaOwnerFeedbackResponse from(Evaluation evaluation) {
        return new IdeaOwnerFeedbackResponse(
                evaluation.getId(),
                evaluation.getOriginalityScore(),
                evaluation.getFeasibilityScore(),
                evaluation.getUsefulnessScore(),
                evaluation.getImpactScore(),
                evaluation.getWeightedScore(),
                evaluation.getFeedback(),
                evaluation.getCreatedAt()
        );
    }
}
