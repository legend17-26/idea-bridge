package com.ideabridge.dto;

import com.ideabridge.entity.Evaluation;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Administrator evaluation moderation row.
 * STRICT PRIVACY GUARANTEE: Never includes evaluator ID, evaluator name, or evaluator email.
 */
public record AdminEvaluationResponse(
        Long id,
        Long ideaId,
        String ideaTitle,
        String ideaCategory,
        Integer originalityScore,
        Integer feasibilityScore,
        Integer usefulnessScore,
        Integer impactScore,
        BigDecimal weightedScore,
        String feedback,
        String moderationStatus,
        String moderationReason,
        Instant moderatedAt,
        Instant createdAt
) {
    public static AdminEvaluationResponse from(Evaluation evaluation) {
        return new AdminEvaluationResponse(
                evaluation.getId(),
                evaluation.getIdea() != null ? evaluation.getIdea().getId() : null,
                evaluation.getIdea() != null ? evaluation.getIdea().getTitle() : "Unknown Idea",
                evaluation.getIdea() != null ? evaluation.getIdea().getCategory() : "",
                evaluation.getOriginalityScore(),
                evaluation.getFeasibilityScore(),
                evaluation.getUsefulnessScore(),
                evaluation.getImpactScore(),
                evaluation.getWeightedScore(),
                evaluation.getFeedback(),
                evaluation.getModerationStatus().name(),
                evaluation.getModerationReason(),
                evaluation.getModeratedAt(),
                evaluation.getCreatedAt()
        );
    }
}
