package com.ideabridge.dto;

import java.math.BigDecimal;

/**
 * Strictly anonymous star rating summary for an Idea.
 * Never exposes any rater's user ID, name, or email.
 * The userRating field is only populated for the current authenticated user's own rating.
 */
public record IdeaRatingSummaryResponse(
        Long ideaId,
        BigDecimal averageRating,
        long ratingCount,
        Integer userRating,
        boolean canRate,
        String reason
) {
}
