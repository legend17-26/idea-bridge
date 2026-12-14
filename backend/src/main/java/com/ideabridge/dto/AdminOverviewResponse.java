package com.ideabridge.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Platform administration overview metrics and recent activity snapshots.
 */
public record AdminOverviewResponse(
        PlatformMetrics metrics,
        List<CategoryDistributionItem> categoryDistribution,
        List<RecentRegistrationItem> recentRegistrations,
        List<RecentIdeaItem> recentIdeas,
        List<ModerationLogResponse> recentModerationActivity
) {
    public record PlatformMetrics(
            long totalUsers,
            long activeUsers,
            long blockedUsers,
            long totalIdeas,
            long visibleIdeas,
            long hiddenIdeas,
            long totalVisibleEvaluations,
            long hiddenEvaluations,
            BigDecimal averagePlatformWeightedScore
    ) {
    }

    public record CategoryDistributionItem(
            String category,
            long totalCount,
            long visibleCount
    ) {
    }

    public record RecentRegistrationItem(
            Long id,
            String fullName,
            String email,
            String role,
            String accountStatus,
            Instant createdAt
    ) {
    }

    public record RecentIdeaItem(
            Long id,
            String title,
            String category,
            String moderationStatus,
            long evaluationCount,
            BigDecimal averageWeightedScore,
            Instant createdAt
    ) {
    }
}
