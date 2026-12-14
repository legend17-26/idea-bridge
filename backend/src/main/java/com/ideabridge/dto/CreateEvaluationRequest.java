package com.ideabridge.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Incoming evaluation payload.
 * Intentionally excludes evaluatorId and weightedScore; both are derived on the backend.
 */
public record CreateEvaluationRequest(
        @NotNull(message = "Originality score is required.")
        @Min(value = 1, message = "Originality score must be between 1 and 10.")
        @Max(value = 10, message = "Originality score must be between 1 and 10.")
        Integer originalityScore,

        @NotNull(message = "Feasibility score is required.")
        @Min(value = 1, message = "Feasibility score must be between 1 and 10.")
        @Max(value = 10, message = "Feasibility score must be between 1 and 10.")
        Integer feasibilityScore,

        @NotNull(message = "Usefulness score is required.")
        @Min(value = 1, message = "Usefulness score must be between 1 and 10.")
        @Max(value = 10, message = "Usefulness score must be between 1 and 10.")
        Integer usefulnessScore,

        @NotNull(message = "Practical/Social Impact score is required.")
        @Min(value = 1, message = "Practical/Social Impact score must be between 1 and 10.")
        @Max(value = 10, message = "Practical/Social Impact score must be between 1 and 10.")
        Integer impactScore,

        @Size(max = 1500, message = "Constructive feedback must not exceed 1500 characters.")
        String feedback
) {
}
