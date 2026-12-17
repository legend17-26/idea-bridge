package com.ideabridge.service;

import com.ideabridge.dto.CreateIdeaRequest;
import com.ideabridge.dto.IdeaResponse;
import com.ideabridge.dto.PagedIdeaResponse;
import com.ideabridge.dto.UpdateIdeaRequest;
import com.ideabridge.entity.Idea;
import com.ideabridge.entity.ModerationStatus;
import com.ideabridge.entity.ModerationTargetType;
import com.ideabridge.entity.Role;
import com.ideabridge.entity.User;
import com.ideabridge.repository.EvaluationRepository;
import com.ideabridge.repository.IdeaRatingRepository;
import com.ideabridge.repository.IdeaRepository;
import com.ideabridge.repository.ModerationLogRepository;
import com.ideabridge.repository.UserRepository;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class IdeaService {

    private static final Logger log = LoggerFactory.getLogger(IdeaService.class);
    private static final int DEFAULT_PAGE_SIZE = 9;
    private static final int MAX_PAGE_SIZE = 50;
    private static final String DELETION_BLOCKED_MESSAGE =
            "This idea cannot be deleted because it already has evaluations.";
    private static final String DELETION_BLOCKED_MODERATION_HISTORY_MESSAGE =
            "This idea cannot be deleted because it has moderation history.";

    private final IdeaRepository ideaRepository;
    private final UserRepository userRepository;
    private final EvaluationRepository evaluationRepository;
    private final ModerationLogRepository moderationLogRepository;
    private IdeaRatingRepository ideaRatingRepository;

    public IdeaService(
            IdeaRepository ideaRepository,
            UserRepository userRepository,
            EvaluationRepository evaluationRepository,
            ModerationLogRepository moderationLogRepository
    ) {
        this.ideaRepository = ideaRepository;
        this.userRepository = userRepository;
        this.evaluationRepository = evaluationRepository;
        this.moderationLogRepository = moderationLogRepository;
    }

    @Autowired(required = false)
    public void setIdeaRatingRepository(IdeaRatingRepository ideaRatingRepository) {
        this.ideaRatingRepository = ideaRatingRepository;
    }

    @Transactional
    public IdeaResponse createIdea(CreateIdeaRequest request, String authenticatedEmail) {
        User owner = findAuthenticatedUser(authenticatedEmail);
        requireNonAdminUser(owner);
        String canonicalCategory = IdeaCategory.normalizeAndValidate(request.category());

        String title = validateTrimmedLength(request.title(), "Idea title", 5, 150);
        String description = validateTrimmedLength(request.description(), "Description", 10, 2000);
        String problemStatement = validateTrimmedLength(request.problemStatement(), "Problem statement", 10, 2000);
        String proposedSolution = validateTrimmedLength(request.proposedSolution(), "Proposed solution", 10, 2000);
        String expectedImpact = validateTrimmedLength(request.expectedImpact(), "Expected impact", 10, 2000);

        Idea idea = new Idea(
                owner,
                title,
                description,
                problemStatement,
                proposedSolution,
                canonicalCategory,
                expectedImpact
        );

        Idea saved = ideaRepository.save(idea);
        return IdeaResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public PagedIdeaResponse getPublicIdeas(String category, String search, int page, int size) {
        String normalizedCategory = null;
        if (category != null && !category.isBlank() && !"all".equalsIgnoreCase(category.trim())) {
            normalizedCategory = IdeaCategory.normalizeAndValidate(category);
        }

        String normalizedKeyword = (search == null || search.isBlank()) ? null : search.trim();
        int safePage = Math.max(page, 0);
        int safeSize = size <= 0 ? DEFAULT_PAGE_SIZE : Math.min(size, MAX_PAGE_SIZE);

        Pageable pageable = PageRequest.of(safePage, safeSize);
        Page<Idea> ideaPage = ideaRepository.searchPublicIdeas(normalizedCategory, normalizedKeyword, pageable);
        List<IdeaResponse> enriched = mapWithAggregates(ideaPage.getContent());

        return PagedIdeaResponse.from(new PageImpl<>(enriched, pageable, ideaPage.getTotalElements()));
    }

    @Transactional(readOnly = true)
    public IdeaResponse getPublicIdeaById(Long id) {
        Idea idea = ideaRepository.findById(id)
                .orElseThrow(() -> new IdeaNotFoundException("Idea not found."));
        if (idea.getModerationStatus() != ModerationStatus.VISIBLE) {
            throw new IdeaNotFoundException("Idea not found.");
        }
        return mapSingleWithAggregate(idea);
    }

    @Transactional(readOnly = true)
    public List<IdeaResponse> getMyIdeas(String authenticatedEmail) {
        User owner = findAuthenticatedUser(authenticatedEmail);
        requireNonAdminUser(owner);
        List<Idea> ownedIdeas = ideaRepository.findByUserIdOrderByCreatedAtDesc(owner.getId());
        return mapWithAggregates(ownedIdeas);
    }

    @Transactional
    public IdeaResponse updateIdea(Long id, UpdateIdeaRequest request, String authenticatedEmail) {
        User currentUser = findAuthenticatedUser(authenticatedEmail);
        requireNonAdminUser(currentUser);
        Idea idea = ideaRepository.findById(id)
                .orElseThrow(() -> new IdeaNotFoundException("Idea not found."));

        verifyOwnership(idea, currentUser);
        if (idea.getModerationStatus() == ModerationStatus.HIDDEN) {
            throw new ModerationConflictException(
                    "This idea is hidden by a moderator and cannot be edited until it is restored."
            );
        }

        String canonicalCategory = IdeaCategory.normalizeAndValidate(request.category());
        idea.setTitle(validateTrimmedLength(request.title(), "Idea title", 5, 150));
        idea.setDescription(validateTrimmedLength(request.description(), "Description", 10, 2000));
        idea.setProblemStatement(validateTrimmedLength(request.problemStatement(), "Problem statement", 10, 2000));
        idea.setProposedSolution(validateTrimmedLength(request.proposedSolution(), "Proposed solution", 10, 2000));
        idea.setCategory(canonicalCategory);
        idea.setExpectedImpact(validateTrimmedLength(request.expectedImpact(), "Expected impact", 10, 2000));

        Idea updated = ideaRepository.save(idea);
        return mapSingleWithAggregate(updated);
    }

    @Transactional
    public void deleteIdea(Long id, String authenticatedEmail) {
        User currentUser = findAuthenticatedUser(authenticatedEmail);
        requireNonAdminUser(currentUser);
        Idea idea = ideaRepository.findById(id)
                .orElseThrow(() -> new IdeaNotFoundException("Idea not found."));

        verifyOwnership(idea, currentUser);
        if (idea.getModerationStatus() == ModerationStatus.HIDDEN) {
            throw new ModerationConflictException(
                    "This idea is hidden by a moderator and cannot be deleted until it is restored."
            );
        }

        if (evaluationRepository.existsByIdeaId(id)) {
            throw new IdeaDeletionBlockedException(DELETION_BLOCKED_MESSAGE);
        }

        if (moderationLogRepository.existsByTargetTypeAndTargetId(ModerationTargetType.IDEA, id)) {
            throw new IdeaDeletionBlockedException(DELETION_BLOCKED_MODERATION_HISTORY_MESSAGE);
        }

        try {
            ideaRepository.delete(idea);
            ideaRepository.flush();
        } catch (DataIntegrityViolationException ex) {
            throw new IdeaDeletionBlockedException(DELETION_BLOCKED_MESSAGE);
        }
    }

    private List<IdeaResponse> mapWithAggregates(List<Idea> ideas) {
        if (ideas.isEmpty()) {
            return List.of();
        }

        List<Long> ideaIds = ideas.stream().map(Idea::getId).toList();
        List<EvaluationRepository.IdeaEvaluationAggregate> aggregates =
                evaluationRepository.findAggregatesByIdeaIds(ideaIds);

        Map<Long, EvaluationRepository.IdeaEvaluationAggregate> aggregateByIdeaId = new HashMap<>();
        if (aggregates != null) {
            for (EvaluationRepository.IdeaEvaluationAggregate agg : aggregates) {
                aggregateByIdeaId.put(agg.getIdeaId(), agg);
            }
        }

        Map<Long, IdeaRatingRepository.IdeaRatingAggregate> ratingByIdeaId = loadRatingAggregatesSafely(ideaIds);

        return ideas.stream()
                .map(idea -> {
                    EvaluationRepository.IdeaEvaluationAggregate agg = aggregateByIdeaId.get(idea.getId());
                    BigDecimal avgEval = (agg != null && agg.getEvaluationCount() > 0)
                            ? EvaluationService.roundAverage(agg.getAverageWeightedScore())
                            : null;
                    long evalCount = agg != null ? agg.getEvaluationCount() : 0L;

                    IdeaRatingRepository.IdeaRatingAggregate ratingAgg = ratingByIdeaId.get(idea.getId());
                    BigDecimal avgStar = (ratingAgg != null && ratingAgg.getRatingCount() > 0)
                            ? IdeaRatingService.roundStarAverage(ratingAgg.getAverageRating())
                            : null;
                    long starCount = ratingAgg != null ? ratingAgg.getRatingCount() : 0L;

                    return IdeaResponse.from(idea, avgEval, evalCount, avgStar, starCount);
                })
                .toList();
    }

    private IdeaResponse mapSingleWithAggregate(Idea idea) {
        EvaluationRepository.IdeaEvaluationAggregate evalAgg =
                evaluationRepository.findAggregateByIdeaId(idea.getId()).orElse(null);
        BigDecimal avgEval = (evalAgg != null && evalAgg.getEvaluationCount() > 0)
                ? EvaluationService.roundAverage(evalAgg.getAverageWeightedScore())
                : null;
        long evalCount = evalAgg != null ? evalAgg.getEvaluationCount() : 0L;

        IdeaRatingRepository.IdeaRatingAggregate ratingAgg = loadSingleRatingAggregateSafely(idea.getId());
        BigDecimal avgStar = (ratingAgg != null && ratingAgg.getRatingCount() > 0)
                ? IdeaRatingService.roundStarAverage(ratingAgg.getAverageRating())
                : null;
        long starCount = ratingAgg != null ? ratingAgg.getRatingCount() : 0L;

        return IdeaResponse.from(idea, avgEval, evalCount, avgStar, starCount);
    }

    private Map<Long, IdeaRatingRepository.IdeaRatingAggregate> loadRatingAggregatesSafely(List<Long> ideaIds) {
        Map<Long, IdeaRatingRepository.IdeaRatingAggregate> ratingByIdeaId = new HashMap<>();
        if (ideaRatingRepository == null || ideaIds == null || ideaIds.isEmpty()) {
            return ratingByIdeaId;
        }
        try {
            List<IdeaRatingRepository.IdeaRatingAggregate> ratingAggregates =
                    ideaRatingRepository.findAggregatesByIdeaIds(ideaIds);
            if (ratingAggregates != null) {
                for (IdeaRatingRepository.IdeaRatingAggregate agg : ratingAggregates) {
                    ratingByIdeaId.put(agg.getIdeaId(), agg);
                }
            }
        } catch (DataAccessException ex) {
            log.warn("Star rating aggregates unavailable; returning ideas without star rating summary. Ensure V005__create_idea_ratings_table.sql is applied. Cause: {}", ex.getMessage());
        }
        return ratingByIdeaId;
    }

    private IdeaRatingRepository.IdeaRatingAggregate loadSingleRatingAggregateSafely(Long ideaId) {
        if (ideaRatingRepository == null || ideaId == null) {
            return null;
        }
        try {
            return ideaRatingRepository.findAggregateByIdeaId(ideaId).orElse(null);
        } catch (DataAccessException ex) {
            log.warn("Star rating aggregate unavailable for ideaId={}; returning idea without star rating summary. Ensure V005__create_idea_ratings_table.sql is applied. Cause: {}", ideaId, ex.getMessage());
            return null;
        }
    }

    private void requireNonAdminUser(User user) {
        if (user.getRole() == Role.ADMIN) {
            throw new IdeaAccessDeniedException(
                    "Administrator accounts are monitoring-only and cannot submit or manage personal ideas."
            );
        }
    }

    private User findAuthenticatedUser(String email) {
        String normalizedEmail = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        return userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new UsernameNotFoundException("Authenticated user account not found."));
    }

    private void verifyOwnership(Idea idea, User currentUser) {
        if (idea.getUser() == null || !idea.getUser().getId().equals(currentUser.getId())) {
            throw new IdeaAccessDeniedException("You do not have permission to modify or delete this idea.");
        }
    }

    private String validateTrimmedLength(String raw, String fieldLabel, int min, int max) {
        String trimmed = raw == null ? "" : raw.trim();
        if (trimmed.length() < min || trimmed.length() > max) {
            throw new IllegalArgumentException(
                    fieldLabel + " must be between " + min + " and " + max + " characters."
            );
        }
        return trimmed;
    }
}
