package com.ideabridge.dto;

/**
 * Authenticated-only evaluation eligibility response for a specific idea.
 * Possible reasons: ELIGIBLE, OWN_IDEA, ALREADY_EVALUATED.
 */
public record EvaluationEligibilityResponse(
        boolean canEvaluate,
        String reason
) {
}
