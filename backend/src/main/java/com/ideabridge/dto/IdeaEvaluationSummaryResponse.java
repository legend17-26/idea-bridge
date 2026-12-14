package com.ideabridge.dto;

import java.math.BigDecimal;

/**
 * Public numerical evaluation summary for an idea.
 * Strictly excludes written feedback, evaluator identity, and submitter identity.
 */
public record IdeaEvaluationSummaryResponse(
        Long ideaId,
        long evaluationCount,
        BigDecimal averageWeightedScore,
        BigDecimal averageOriginality,
        BigDecimal averageFeasibility,
        BigDecimal averageUsefulness,
        BigDecimal averageImpact
) {
    public static IdeaEvaluationSummaryResponse empty(Long ideaId) {
        return new IdeaEvaluationSummaryResponse(ideaId, 0L, null, null, null, null, null);
    }
}
