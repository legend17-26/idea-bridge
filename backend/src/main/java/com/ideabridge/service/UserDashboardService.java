package com.ideabridge.service;

import com.ideabridge.dto.UserDashboardResponse;
import com.ideabridge.dto.UserDashboardResponse.ProfileSummary;
import com.ideabridge.dto.UserDashboardResponse.RecentActivityItem;
import com.ideabridge.dto.UserDashboardResponse.RecentAnonymousFeedbackItem;
import com.ideabridge.dto.UserDashboardResponse.StatsSummary;
import com.ideabridge.entity.Evaluation;
import com.ideabridge.entity.Idea;
import com.ideabridge.entity.ModerationStatus;
import com.ideabridge.entity.User;
import com.ideabridge.repository.EvaluationRepository;
import com.ideabridge.repository.IdeaRepository;
import com.ideabridge.repository.UserRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserDashboardService {

    private static final int MAX_RECENT_FEEDBACK = 5;
    private static final int MAX_RECENT_ACTIVITY = 10;

    private final UserRepository userRepository;
    private final IdeaRepository ideaRepository;
    private final EvaluationRepository evaluationRepository;

    public UserDashboardService(
            UserRepository userRepository,
            IdeaRepository ideaRepository,
            EvaluationRepository evaluationRepository
    ) {
        this.userRepository = userRepository;
        this.ideaRepository = ideaRepository;
        this.evaluationRepository = evaluationRepository;
    }

    @Transactional(readOnly = true)
    public UserDashboardResponse getDashboardForUser(String authenticatedEmail) {
        String normalizedEmail = authenticatedEmail == null
                ? ""
                : authenticatedEmail.trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new UsernameNotFoundException("Authenticated user account not found."));

        Long userId = user.getId();

        long totalIdeasSubmitted = ideaRepository.countByUserId(userId);
        EvaluationRepository.OwnerEvaluationAggregate ownerStats =
                evaluationRepository.findOwnerVisibleEvaluationStats(userId);

        long evaluatedIdeasCount = ownerStats != null ? ownerStats.getEvaluatedIdeasCount() : 0L;
        long totalEvaluationsReceived = ownerStats != null ? ownerStats.getTotalEvaluationsReceived() : 0L;
        BigDecimal averageWeightedScore = totalEvaluationsReceived > 0 && ownerStats != null
                ? EvaluationService.roundAverage(ownerStats.getAverageWeightedScore())
                : null;

        // Per approved specification: includes all evaluations submitted by the user
        // so moderation never inadvertently tips off a moderated evaluator.
        long evaluationsGiven = evaluationRepository.countByEvaluatorId(userId);

        List<RecentAnonymousFeedbackItem> recentFeedback = evaluationRepository
                .findRecentVisibleFeedbackForOwner(userId, PageRequest.of(0, MAX_RECENT_FEEDBACK))
                .stream()
                .map(eval -> new RecentAnonymousFeedbackItem(
                        eval.getId(),
                        eval.getIdea().getId(),
                        eval.getIdea().getTitle(),
                        eval.getWeightedScore(),
                        eval.getFeedback(),
                        eval.getCreatedAt()
                ))
                .toList();

        List<RecentActivityItem> recentActivity = buildRecentActivity(userId);

        ProfileSummary profile = new ProfileSummary(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole().name(),
                user.getAccountStatus().name(),
                user.getCreatedAt()
        );

        StatsSummary stats = new StatsSummary(
                totalIdeasSubmitted,
                evaluatedIdeasCount,
                totalEvaluationsReceived,
                averageWeightedScore,
                evaluationsGiven
        );

        return new UserDashboardResponse(profile, stats, recentFeedback, recentActivity);
    }

    private List<RecentActivityItem> buildRecentActivity(Long userId) {
        List<RecentActivityItem> items = new ArrayList<>();

        List<Idea> recentIdeas = ideaRepository.findTop5ByUserIdOrderByCreatedAtDescIdDesc(userId);
        for (Idea idea : recentIdeas) {
            String statusNote = idea.getModerationStatus() == ModerationStatus.HIDDEN
                    ? "Category: " + idea.getCategory() + " (Hidden by Moderator)"
                    : "Category: " + idea.getCategory();
            items.add(new RecentActivityItem(
                    "IDEA_SUBMITTED",
                    "Submitted \"" + idea.getTitle() + "\"",
                    statusNote,
                    idea.getId(),
                    idea.getCreatedAt()
            ));
        }

        List<Evaluation> recentReceived = evaluationRepository
                .findRecentVisibleReceivedEvaluationsForOwner(userId, PageRequest.of(0, 5));
        for (Evaluation eval : recentReceived) {
            items.add(new RecentActivityItem(
                    "FEEDBACK_RECEIVED",
                    "Received anonymous evaluation on \"" + eval.getIdea().getTitle() + "\"",
                    "Weighted score: " + eval.getWeightedScore() + " / 10",
                    eval.getIdea().getId(),
                    eval.getCreatedAt()
            ));
        }

        List<Evaluation> recentGiven = evaluationRepository
                .findRecentEvaluationsGivenByUser(userId, PageRequest.of(0, 5));
        for (Evaluation eval : recentGiven) {
            items.add(new RecentActivityItem(
                    "EVALUATION_GIVEN",
                    "Evaluated \"" + eval.getIdea().getTitle() + "\"",
                    "Weighted score given: " + eval.getWeightedScore() + " / 10",
                    eval.getIdea().getId(),
                    eval.getCreatedAt()
            ));
        }

        items.sort(Comparator.comparing(
                RecentActivityItem::timestamp,
                Comparator.nullsLast(Comparator.reverseOrder())
        ));

        if (items.size() > MAX_RECENT_ACTIVITY) {
            return items.subList(0, MAX_RECENT_ACTIVITY);
        }
        return items;
    }
}
