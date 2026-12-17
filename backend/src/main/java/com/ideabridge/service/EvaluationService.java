package com.ideabridge.service;

import com.ideabridge.dto.CreateEvaluationRequest;
import com.ideabridge.dto.EvaluationEligibilityResponse;
import com.ideabridge.dto.EvaluationSubmissionResponse;
import com.ideabridge.dto.IdeaEvaluationSummaryResponse;
import com.ideabridge.dto.IdeaOwnerFeedbackResponse;
import com.ideabridge.dto.PagedOwnerFeedbackResponse;
import com.ideabridge.entity.Evaluation;
import com.ideabridge.entity.Idea;
import com.ideabridge.entity.ModerationStatus;
import com.ideabridge.entity.Role;
import com.ideabridge.entity.User;
import com.ideabridge.repository.EvaluationRepository;
import com.ideabridge.repository.IdeaRepository;
import com.ideabridge.repository.UserRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EvaluationService {

    private static final BigDecimal WEIGHT_ORIGINALITY = new BigDecimal("0.30");
    private static final BigDecimal WEIGHT_FEASIBILITY = new BigDecimal("0.25");
    private static final BigDecimal WEIGHT_USEFULNESS = new BigDecimal("0.25");
    private static final BigDecimal WEIGHT_IMPACT = new BigDecimal("0.20");

    private static final int DEFAULT_FEEDBACK_PAGE_SIZE = 5;
    private static final int MAX_FEEDBACK_PAGE_SIZE = 25;

    private final EvaluationRepository evaluationRepository;
    private final IdeaRepository ideaRepository;
    private final UserRepository userRepository;

    public EvaluationService(
            EvaluationRepository evaluationRepository,
            IdeaRepository ideaRepository,
            UserRepository userRepository
    ) {
        this.evaluationRepository = evaluationRepository;
        this.ideaRepository = ideaRepository;
        this.userRepository = userRepository;
    }

    public BigDecimal calculateWeightedScore(
            int originalityScore,
            int feasibilityScore,
            int usefulnessScore,
            int impactScore
    ) {
        validateScoreRange(originalityScore, "Originality");
        validateScoreRange(feasibilityScore, "Feasibility");
        validateScoreRange(usefulnessScore, "Usefulness");
        validateScoreRange(impactScore, "Practical/Social Impact");

        BigDecimal total = BigDecimal.valueOf(originalityScore).multiply(WEIGHT_ORIGINALITY)
                .add(BigDecimal.valueOf(feasibilityScore).multiply(WEIGHT_FEASIBILITY))
                .add(BigDecimal.valueOf(usefulnessScore).multiply(WEIGHT_USEFULNESS))
                .add(BigDecimal.valueOf(impactScore).multiply(WEIGHT_IMPACT));

        return total.setScale(2, RoundingMode.HALF_UP);
    }

    @Transactional
    public EvaluationSubmissionResponse submitEvaluation(
            Long ideaId,
            CreateEvaluationRequest request,
            String authenticatedEmail
    ) {
        User evaluator = findAuthenticatedUser(authenticatedEmail);
        if (evaluator.getRole() == Role.ADMIN) {
            throw new IdeaAccessDeniedException(
                    "Administrator accounts are monitoring-only and cannot submit evaluations."
            );
        }
        Idea idea = ideaRepository.findById(ideaId)
                .orElseThrow(() -> new IdeaNotFoundException("Idea not found."));
        if (idea.getModerationStatus() != ModerationStatus.VISIBLE) {
            throw new IdeaNotFoundException("Idea not found.");
        }

        if (idea.getUser() != null && idea.getUser().getId().equals(evaluator.getId())) {
            throw new SelfEvaluationException("You cannot evaluate your own idea.");
        }

        if (evaluationRepository.existsByIdeaIdAndEvaluatorId(ideaId, evaluator.getId())) {
            throw new DuplicateEvaluationException("You have already evaluated this idea.");
        }

        BigDecimal weightedScore = calculateWeightedScore(
                request.originalityScore(),
                request.feasibilityScore(),
                request.usefulnessScore(),
                request.impactScore()
        );

        String normalizedFeedback = normalizeFeedback(request.feedback());

        Evaluation evaluation = new Evaluation(
                idea,
                evaluator,
                request.originalityScore(),
                request.feasibilityScore(),
                request.usefulnessScore(),
                request.impactScore(),
                weightedScore,
                normalizedFeedback
        );

        try {
            Evaluation saved = evaluationRepository.saveAndFlush(evaluation);
            return EvaluationSubmissionResponse.from(saved);
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateEvaluationException("You have already evaluated this idea.");
        }
    }

    @Transactional(readOnly = true)
    public IdeaEvaluationSummaryResponse getPublicSummary(Long ideaId) {
        Idea idea = ideaRepository.findById(ideaId)
                .orElseThrow(() -> new IdeaNotFoundException("Idea not found."));
        if (idea.getModerationStatus() != ModerationStatus.VISIBLE) {
            throw new IdeaNotFoundException("Idea not found.");
        }

        return evaluationRepository.findAggregateByIdeaId(ideaId)
                .map(agg -> new IdeaEvaluationSummaryResponse(
                        ideaId,
                        agg.getEvaluationCount(),
                        roundAverage(agg.getAverageWeightedScore()),
                        roundAverage(agg.getAverageOriginality()),
                        roundAverage(agg.getAverageFeasibility()),
                        roundAverage(agg.getAverageUsefulness()),
                        roundAverage(agg.getAverageImpact())
                ))
                .orElseGet(() -> IdeaEvaluationSummaryResponse.empty(ideaId));
    }

    @Transactional(readOnly = true)
    public EvaluationEligibilityResponse getEligibilityStatus(Long ideaId, String authenticatedEmail) {
        User currentUser = findAuthenticatedUser(authenticatedEmail);
        Idea idea = ideaRepository.findById(ideaId)
                .orElseThrow(() -> new IdeaNotFoundException("Idea not found."));
        if (idea.getModerationStatus() != ModerationStatus.VISIBLE) {
            throw new IdeaNotFoundException("Idea not found.");
        }

        if (currentUser.getRole() == Role.ADMIN) {
            return new EvaluationEligibilityResponse(false, "ADMIN_MONITORING_ONLY");
        }

        if (idea.getUser() != null && idea.getUser().getId().equals(currentUser.getId())) {
            return new EvaluationEligibilityResponse(false, "OWN_IDEA");
        }

        if (evaluationRepository.existsByIdeaIdAndEvaluatorId(ideaId, currentUser.getId())) {
            return new EvaluationEligibilityResponse(false, "ALREADY_EVALUATED");
        }

        return new EvaluationEligibilityResponse(true, "ELIGIBLE");
    }

    @Transactional(readOnly = true)
    public PagedOwnerFeedbackResponse getOwnerFeedback(
            Long ideaId,
            String authenticatedEmail,
            int page,
            int size
    ) {
        User currentUser = findAuthenticatedUser(authenticatedEmail);
        Idea idea = ideaRepository.findById(ideaId)
                .orElseThrow(() -> new IdeaNotFoundException("Idea not found."));

        if (idea.getUser() == null || !idea.getUser().getId().equals(currentUser.getId())) {
            throw new IdeaAccessDeniedException("Only the owner of this idea can view written feedback.");
        }

        int safePage = Math.max(page, 0);
        int safeSize = size <= 0 ? DEFAULT_FEEDBACK_PAGE_SIZE : Math.min(size, MAX_FEEDBACK_PAGE_SIZE);
        Pageable pageable = PageRequest.of(safePage, safeSize);

        Page<IdeaOwnerFeedbackResponse> feedbackPage = evaluationRepository
                .findByIdeaIdAndModerationStatusOrderByCreatedAtDescIdDesc(
                        ideaId,
                        ModerationStatus.VISIBLE,
                        pageable
                )
                .map(IdeaOwnerFeedbackResponse::from);

        return PagedOwnerFeedbackResponse.from(feedbackPage);
    }

    public static BigDecimal roundAverage(Number rawAverage) {
        if (rawAverage == null) {
            return null;
        }
        if (rawAverage instanceof BigDecimal bd) {
            return bd.setScale(2, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(rawAverage.doubleValue()).setScale(2, RoundingMode.HALF_UP);
    }

    private void validateScoreRange(int score, String criterionName) {
        if (score < 1 || score > 10) {
            throw new IllegalArgumentException(criterionName + " score must be between 1 and 10.");
        }
    }

    private String normalizeFeedback(String rawFeedback) {
        if (rawFeedback == null) {
            return null;
        }
        String trimmed = rawFeedback.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private User findAuthenticatedUser(String email) {
        String normalizedEmail = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        return userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new UsernameNotFoundException("Authenticated user account not found."));
    }
}
