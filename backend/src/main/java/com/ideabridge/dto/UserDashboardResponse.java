package com.ideabridge.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Authenticated user's personal dashboard response.
 * Strictly preserves evaluator anonymity and owner-only feedback visibility.
 */
public record UserDashboardResponse(
        ProfileSummary profile,
        StatsSummary stats,
        List<RecentAnonymousFeedbackItem> recentAnonymousFeedback,
        List<RecentActivityItem> recentActivity
) {
    public record ProfileSummary(
            Long id,
            String fullName,
            String email,
            String role,
            String accountStatus,
            Instant createdAt
    ) {
    }

    public record StatsSummary(
            long totalIdeasSubmitted,
            long evaluatedIdeasCount,
            long totalEvaluationsReceived,
            BigDecimal averageWeightedScore,
            long evaluationsGiven
    ) {
    }

    public record RecentAnonymousFeedbackItem(
            Long evaluationId,
            Long ideaId,
            String ideaTitle,
            BigDecimal weightedScore,
            String feedback,
            Instant createdAt
    ) {
    }

    public record RecentActivityItem(
            String type,
            String title,
            String detail,
            Long ideaId,
            Instant timestamp
    ) {
    }
}
