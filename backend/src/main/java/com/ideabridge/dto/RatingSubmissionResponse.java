package com.ideabridge.dto;

import java.math.BigDecimal;

/**
 * Anonymous confirmation response after submitting or updating a 1-5 star rating.
 * Intentionally excludes user ID, email, and name.
 */
public record RatingSubmissionResponse(
        String message,
        Long ideaId,
        int userRating,
        BigDecimal averageRating,
        long ratingCount,
        boolean updated
) {
}
