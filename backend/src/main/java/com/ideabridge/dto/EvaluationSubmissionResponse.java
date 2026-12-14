package com.ideabridge.dto;

import com.ideabridge.entity.Evaluation;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Confirmation returned to the evaluator upon submitting their own evaluation.
 * Contains the backend-calculated weighted score without exposing any other user's data.
 */
public record EvaluationSubmissionResponse(
        String message,
        Long id,
        Long ideaId,
        Integer originalityScore,
        Integer feasibilityScore,
        Integer usefulnessScore,
        Integer impactScore,
        BigDecimal weightedScore,
        boolean hasFeedback,
        Instant createdAt
) {
    public static EvaluationSubmissionResponse from(Evaluation evaluation) {
        return new EvaluationSubmissionResponse(
                "Evaluation submitted successfully.",
                evaluation.getId(),
                evaluation.getIdea().getId(),
                evaluation.getOriginalityScore(),
                evaluation.getFeasibilityScore(),
                evaluation.getUsefulnessScore(),
                evaluation.getImpactScore(),
                evaluation.getWeightedScore(),
                evaluation.getFeedback() != null && !evaluation.getFeedback().isBlank(),
                evaluation.getCreatedAt()
        );
    }
}
