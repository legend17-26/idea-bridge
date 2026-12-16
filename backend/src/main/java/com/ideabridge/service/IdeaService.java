package com.ideabridge.service;

import com.ideabridge.dto.CreateIdeaRequest;
import com.ideabridge.dto.IdeaResponse;
import com.ideabridge.dto.PagedIdeaResponse;
import com.ideabridge.dto.UpdateIdeaRequest;
import com.ideabridge.entity.Idea;
import com.ideabridge.entity.ModerationStatus;
import com.ideabridge.entity.ModerationTargetType;
import com.ideabridge.entity.User;
import com.ideabridge.repository.EvaluationRepository;
import com.ideabridge.repository.IdeaRepository;
import com.ideabridge.repository.ModerationLogRepository;
import com.ideabridge.repository.UserRepository;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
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

    @Transactional
    public IdeaResponse createIdea(CreateIdeaRequest request, String authenticatedEmail) {
        User owner = findAuthenticatedUser(authenticatedEmail);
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
        List<Idea> ownedIdeas = ideaRepository.findByUserIdOrderByCreatedAtDesc(owner.getId());
        return mapWithAggregates(ownedIdeas);
    }

    @Transactional
    public IdeaResponse updateIdea(Long id, UpdateIdeaRequest request, String authenticatedEmail) {
        User currentUser = findAuthenticatedUser(authenticatedEmail);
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

        return ideas.stream()
                .map(idea -> {
                    EvaluationRepository.IdeaEvaluationAggregate agg = aggregateByIdeaId.get(idea.getId());
                    if (agg == null || agg.getEvaluationCount() <= 0) {
                        return IdeaResponse.from(idea);
                    }
                    BigDecimal avg = EvaluationService.roundAverage(agg.getAverageWeightedScore());
                    return IdeaResponse.from(idea, avg, agg.getEvaluationCount());
                })
                .toList();
    }

    private IdeaResponse mapSingleWithAggregate(Idea idea) {
        return evaluationRepository.findAggregateByIdeaId(idea.getId())
                .filter(agg -> agg.getEvaluationCount() > 0)
                .map(agg -> IdeaResponse.from(
                        idea,
                        EvaluationService.roundAverage(agg.getAverageWeightedScore()),
                        agg.getEvaluationCount()
                ))
                .orElseGet(() -> IdeaResponse.from(idea));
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
