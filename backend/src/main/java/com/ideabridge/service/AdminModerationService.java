package com.ideabridge.service;

import com.ideabridge.dto.AdminEvaluationResponse;
import com.ideabridge.dto.AdminIdeaResponse;
import com.ideabridge.dto.AdminOverviewResponse;
import com.ideabridge.dto.AdminOverviewResponse.CategoryDistributionItem;
import com.ideabridge.dto.AdminOverviewResponse.PlatformMetrics;
import com.ideabridge.dto.AdminOverviewResponse.RecentIdeaItem;
import com.ideabridge.dto.AdminOverviewResponse.RecentRegistrationItem;
import com.ideabridge.dto.AdminUserResponse;
import com.ideabridge.dto.ModerationActionRequest;
import com.ideabridge.dto.ModerationLogResponse;
import com.ideabridge.dto.PagedAdminEvaluationResponse;
import com.ideabridge.dto.PagedAdminIdeaResponse;
import com.ideabridge.dto.PagedAdminUserResponse;
import com.ideabridge.dto.PagedModerationLogResponse;
import com.ideabridge.entity.AccountStatus;
import com.ideabridge.entity.Evaluation;
import com.ideabridge.entity.Idea;
import com.ideabridge.entity.ModerationActionType;
import com.ideabridge.entity.ModerationLog;
import com.ideabridge.entity.ModerationStatus;
import com.ideabridge.entity.ModerationTargetType;
import com.ideabridge.entity.Role;
import com.ideabridge.entity.User;
import com.ideabridge.repository.EvaluationRepository;
import com.ideabridge.repository.IdeaRepository;
import com.ideabridge.repository.ModerationLogRepository;
import com.ideabridge.repository.UserRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class AdminModerationService {

    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 50;
    private static final int OVERVIEW_RECENT_MODERATION_LIMIT = 8;

    private final UserRepository userRepository;
    private final IdeaRepository ideaRepository;
    private final EvaluationRepository evaluationRepository;
    private final ModerationLogRepository moderationLogRepository;
    private final SessionRegistry sessionRegistry;

    public AdminModerationService(
            UserRepository userRepository,
            IdeaRepository ideaRepository,
            EvaluationRepository evaluationRepository,
            ModerationLogRepository moderationLogRepository,
            ObjectProvider<SessionRegistry> sessionRegistryProvider
    ) {
        this.userRepository = userRepository;
        this.ideaRepository = ideaRepository;
        this.evaluationRepository = evaluationRepository;
        this.moderationLogRepository = moderationLogRepository;
        this.sessionRegistry = sessionRegistryProvider.getIfAvailable();
    }

    @Transactional(readOnly = true)
    public AdminOverviewResponse getOverview() {
        long totalUsers = userRepository.count();
        long activeUsers = userRepository.countByAccountStatus(AccountStatus.ACTIVE);
        long blockedUsers = userRepository.countByAccountStatus(AccountStatus.BLOCKED);

        long totalIdeas = ideaRepository.count();
        long visibleIdeas = ideaRepository.countByModerationStatus(ModerationStatus.VISIBLE);
        long hiddenIdeas = ideaRepository.countByModerationStatus(ModerationStatus.HIDDEN);

        EvaluationRepository.PlatformEvaluationAggregate platformAggregate =
                evaluationRepository.findPlatformVisibleAggregate();
        long totalVisibleEvaluations = platformAggregate != null
                ? platformAggregate.getVisibleEvaluationCount()
                : 0L;
        BigDecimal averagePlatformWeightedScore = totalVisibleEvaluations > 0 && platformAggregate != null
                ? EvaluationService.roundAverage(platformAggregate.getAverageWeightedScore())
                : null;
        long hiddenEvaluations = evaluationRepository.countByModerationStatus(ModerationStatus.HIDDEN);

        PlatformMetrics metrics = new PlatformMetrics(
                totalUsers,
                activeUsers,
                blockedUsers,
                totalIdeas,
                visibleIdeas,
                hiddenIdeas,
                totalVisibleEvaluations,
                hiddenEvaluations,
                averagePlatformWeightedScore
        );

        List<CategoryDistributionItem> categoryDistribution = ideaRepository.findCategoryDistribution()
                .stream()
                .map(row -> new CategoryDistributionItem(
                        row.getCategory(),
                        row.getTotalCount(),
                        row.getVisibleCount()
                ))
                .toList();

        List<RecentRegistrationItem> recentRegistrations = userRepository.findTop5ByOrderByCreatedAtDescIdDesc()
                .stream()
                .map(user -> new RecentRegistrationItem(
                        user.getId(),
                        user.getFullName(),
                        user.getEmail(),
                        user.getRole().name(),
                        user.getAccountStatus().name(),
                        user.getCreatedAt()
                ))
                .toList();

        List<Idea> recentIdeaEntities = ideaRepository.findTop5ByOrderByCreatedAtDescIdDesc();
        Map<Long, EvaluationRepository.IdeaEvaluationAggregate> recentIdeaAggregates =
                loadIdeaAggregates(recentIdeaEntities);
        List<RecentIdeaItem> recentIdeas = recentIdeaEntities.stream()
                .map(idea -> {
                    EvaluationRepository.IdeaEvaluationAggregate agg = recentIdeaAggregates.get(idea.getId());
                    long evalCount = agg != null ? agg.getEvaluationCount() : 0L;
                    BigDecimal avg = evalCount > 0
                            ? EvaluationService.roundAverage(agg.getAverageWeightedScore())
                            : null;
                    return new RecentIdeaItem(
                            idea.getId(),
                            idea.getTitle(),
                            idea.getCategory(),
                            idea.getModerationStatus().name(),
                            evalCount,
                            avg,
                            idea.getCreatedAt()
                    );
                })
                .toList();

        List<ModerationLogResponse> recentModerationActivity = moderationLogRepository
                .findRecentLogs(PageRequest.of(0, OVERVIEW_RECENT_MODERATION_LIMIT))
                .stream()
                .map(ModerationLogResponse::from)
                .toList();

        return new AdminOverviewResponse(
                metrics,
                categoryDistribution,
                recentRegistrations,
                recentIdeas,
                recentModerationActivity
        );
    }

    @Transactional(readOnly = true)
    public PagedAdminUserResponse getUsers(String search, String status, int page, int size) {
        String normalizedKeyword = normalizeKeyword(search);
        AccountStatus accountStatus = parseAccountStatus(status);
        Pageable pageable = buildPageable(page, size);

        Page<User> userPage = userRepository.searchUsersForAdmin(normalizedKeyword, accountStatus, pageable);
        List<User> users = userPage.getContent();

        Map<Long, Long> ideaCountMap = new HashMap<>();
        Map<Long, Long> evalCountMap = new HashMap<>();
        if (!users.isEmpty()) {
            List<Long> userIds = users.stream().map(User::getId).toList();
            for (IdeaRepository.UserCountProjection row : ideaRepository.countIdeasByUserIds(userIds)) {
                ideaCountMap.put(row.getUserId(), row.getTotalCount());
            }
            for (IdeaRepository.UserCountProjection row : evaluationRepository.countEvaluationsByEvaluatorIds(userIds)) {
                evalCountMap.put(row.getUserId(), row.getTotalCount());
            }
        }

        List<AdminUserResponse> mapped = users.stream()
                .map(u -> AdminUserResponse.from(
                        u,
                        ideaCountMap.getOrDefault(u.getId(), 0L),
                        evalCountMap.getOrDefault(u.getId(), 0L)
                ))
                .toList();

        return PagedAdminUserResponse.from(new PageImpl<>(mapped, pageable, userPage.getTotalElements()));
    }

    @Transactional
    public AdminUserResponse blockUser(Long targetUserId, ModerationActionRequest request, String adminEmail) {
        String reason = normalizeReason(request);
        User admin = findAuthenticatedAdmin(adminEmail);
        User target = userRepository.findByIdForUpdate(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));

        if (target.getId().equals(admin.getId())) {
            throw new ModerationOperationForbiddenException("Administrators cannot block their own account.");
        }
        if (target.getRole() == Role.ADMIN) {
            throw new ModerationOperationForbiddenException(
                    "Administrator accounts cannot be blocked or demoted through this endpoint."
            );
        }
        if (target.getAccountStatus() == AccountStatus.BLOCKED) {
            throw new ModerationConflictException("User account is already blocked.");
        }

        String previousStatus = target.getAccountStatus().name();
        target.setAccountStatus(AccountStatus.BLOCKED);
        target.setBlockedReason(reason);
        target.setBlockedAt(Instant.now());
        target.setBlockedBy(admin.getId());
        User saved = userRepository.save(target);

        moderationLogRepository.save(new ModerationLog(
                admin,
                ModerationActionType.BLOCK_USER,
                ModerationTargetType.USER,
                saved.getId(),
                reason,
                previousStatus,
                AccountStatus.BLOCKED.name()
        ));

        schedulePostCommitSessionExpiration(saved.getEmail());

        long ideasCount = ideaRepository.countByUserId(saved.getId());
        long evalsCount = evaluationRepository.countByEvaluatorId(saved.getId());
        return AdminUserResponse.from(saved, ideasCount, evalsCount);
    }

    @Transactional
    public AdminUserResponse unblockUser(Long targetUserId, ModerationActionRequest request, String adminEmail) {
        String reason = normalizeReason(request);
        User admin = findAuthenticatedAdmin(adminEmail);
        User target = userRepository.findByIdForUpdate(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));

        if (target.getId().equals(admin.getId())) {
            throw new ModerationOperationForbiddenException("Administrators cannot modify their own restriction status.");
        }
        if (target.getAccountStatus() == AccountStatus.ACTIVE) {
            throw new ModerationConflictException("User account is already active.");
        }

        String previousStatus = target.getAccountStatus().name();
        target.setAccountStatus(AccountStatus.ACTIVE);
        target.setBlockedReason(null);
        target.setBlockedAt(null);
        target.setBlockedBy(null);
        User saved = userRepository.save(target);

        moderationLogRepository.save(new ModerationLog(
                admin,
                ModerationActionType.UNBLOCK_USER,
                ModerationTargetType.USER,
                saved.getId(),
                reason,
                previousStatus,
                AccountStatus.ACTIVE.name()
        ));

        long ideasCount = ideaRepository.countByUserId(saved.getId());
        long evalsCount = evaluationRepository.countByEvaluatorId(saved.getId());
        return AdminUserResponse.from(saved, ideasCount, evalsCount);
    }

    @Transactional(readOnly = true)
    public PagedAdminIdeaResponse getIdeas(String search, String category, String status, int page, int size) {
        String normalizedCategory = null;
        if (category != null && !category.isBlank() && !"all".equalsIgnoreCase(category.trim())) {
            normalizedCategory = IdeaCategory.normalizeAndValidate(category);
        }
        String normalizedKeyword = normalizeKeyword(search);
        ModerationStatus moderationStatus = parseModerationStatus(status);
        Pageable pageable = buildPageable(page, size);

        Page<Idea> ideaPage = ideaRepository.searchIdeasForAdmin(
                normalizedCategory,
                normalizedKeyword,
                moderationStatus,
                pageable
        );
        List<Idea> ideas = ideaPage.getContent();
        Map<Long, EvaluationRepository.IdeaEvaluationAggregate> aggregateMap = loadIdeaAggregates(ideas);

        List<AdminIdeaResponse> mapped = ideas.stream()
                .map(idea -> {
                    EvaluationRepository.IdeaEvaluationAggregate agg = aggregateMap.get(idea.getId());
                    long evalCount = agg != null ? agg.getEvaluationCount() : 0L;
                    BigDecimal avg = evalCount > 0
                            ? EvaluationService.roundAverage(agg.getAverageWeightedScore())
                            : null;
                    return AdminIdeaResponse.from(idea, avg, evalCount);
                })
                .toList();

        return PagedAdminIdeaResponse.from(new PageImpl<>(mapped, pageable, ideaPage.getTotalElements()));
    }

    @Transactional
    public AdminIdeaResponse hideIdea(Long ideaId, ModerationActionRequest request, String adminEmail) {
        String reason = normalizeReason(request);
        User admin = findAuthenticatedAdmin(adminEmail);
        Idea idea = ideaRepository.findByIdForUpdate(ideaId)
                .orElseThrow(() -> new IdeaNotFoundException("Idea not found."));

        if (idea.getModerationStatus() == ModerationStatus.HIDDEN) {
            throw new ModerationConflictException("Idea is already hidden.");
        }

        String previousStatus = idea.getModerationStatus().name();
        idea.setModerationStatus(ModerationStatus.HIDDEN);
        idea.setModerationReason(reason);
        idea.setModeratedAt(Instant.now());
        idea.setModeratedBy(admin.getId());
        Idea saved = ideaRepository.save(idea);

        moderationLogRepository.save(new ModerationLog(
                admin,
                ModerationActionType.HIDE_IDEA,
                ModerationTargetType.IDEA,
                saved.getId(),
                reason,
                previousStatus,
                ModerationStatus.HIDDEN.name()
        ));

        return toAdminIdeaResponse(saved);
    }

    @Transactional
    public AdminIdeaResponse restoreIdea(Long ideaId, ModerationActionRequest request, String adminEmail) {
        String reason = normalizeReason(request);
        User admin = findAuthenticatedAdmin(adminEmail);
        Idea idea = ideaRepository.findByIdForUpdate(ideaId)
                .orElseThrow(() -> new IdeaNotFoundException("Idea not found."));

        if (idea.getModerationStatus() == ModerationStatus.VISIBLE) {
            throw new ModerationConflictException("Idea is already visible.");
        }

        String previousStatus = idea.getModerationStatus().name();
        idea.setModerationStatus(ModerationStatus.VISIBLE);
        idea.setModerationReason(null);
        idea.setModeratedAt(null);
        idea.setModeratedBy(null);
        Idea saved = ideaRepository.save(idea);

        moderationLogRepository.save(new ModerationLog(
                admin,
                ModerationActionType.RESTORE_IDEA,
                ModerationTargetType.IDEA,
                saved.getId(),
                reason,
                previousStatus,
                ModerationStatus.VISIBLE.name()
        ));

        return toAdminIdeaResponse(saved);
    }

    @Transactional(readOnly = true)
    public PagedAdminEvaluationResponse getEvaluations(
            String search,
            String status,
            boolean onlyWithFeedback,
            int page,
            int size
    ) {
        String normalizedKeyword = normalizeKeyword(search);
        ModerationStatus moderationStatus = parseModerationStatus(status);
        Pageable pageable = buildPageable(page, size);

        Page<AdminEvaluationResponse> mappedPage = evaluationRepository
                .searchEvaluationsForAdmin(normalizedKeyword, moderationStatus, onlyWithFeedback, pageable)
                .map(AdminEvaluationResponse::from);

        return PagedAdminEvaluationResponse.from(mappedPage);
    }

    @Transactional
    public AdminEvaluationResponse hideEvaluation(Long evaluationId, ModerationActionRequest request, String adminEmail) {
        String reason = normalizeReason(request);
        User admin = findAuthenticatedAdmin(adminEmail);
        Evaluation evaluation = evaluationRepository.findByIdForUpdate(evaluationId)
                .orElseThrow(() -> new ResourceNotFoundException("Evaluation not found."));

        if (evaluation.getModerationStatus() == ModerationStatus.HIDDEN) {
            throw new ModerationConflictException("Evaluation is already hidden.");
        }

        String previousStatus = evaluation.getModerationStatus().name();
        evaluation.setModerationStatus(ModerationStatus.HIDDEN);
        evaluation.setModerationReason(reason);
        evaluation.setModeratedAt(Instant.now());
        evaluation.setModeratedBy(admin.getId());
        Evaluation saved = evaluationRepository.save(evaluation);

        moderationLogRepository.save(new ModerationLog(
                admin,
                ModerationActionType.HIDE_EVALUATION,
                ModerationTargetType.EVALUATION,
                saved.getId(),
                reason,
                previousStatus,
                ModerationStatus.HIDDEN.name()
        ));

        return AdminEvaluationResponse.from(saved);
    }

    @Transactional
    public AdminEvaluationResponse restoreEvaluation(
            Long evaluationId,
            ModerationActionRequest request,
            String adminEmail
    ) {
        String reason = normalizeReason(request);
        User admin = findAuthenticatedAdmin(adminEmail);
        Evaluation evaluation = evaluationRepository.findByIdForUpdate(evaluationId)
                .orElseThrow(() -> new ResourceNotFoundException("Evaluation not found."));

        if (evaluation.getModerationStatus() == ModerationStatus.VISIBLE) {
            throw new ModerationConflictException("Evaluation is already visible.");
        }

        String previousStatus = evaluation.getModerationStatus().name();
        evaluation.setModerationStatus(ModerationStatus.VISIBLE);
        evaluation.setModerationReason(null);
        evaluation.setModeratedAt(null);
        evaluation.setModeratedBy(null);
        Evaluation saved = evaluationRepository.save(evaluation);

        moderationLogRepository.save(new ModerationLog(
                admin,
                ModerationActionType.RESTORE_EVALUATION,
                ModerationTargetType.EVALUATION,
                saved.getId(),
                reason,
                previousStatus,
                ModerationStatus.VISIBLE.name()
        ));

        return AdminEvaluationResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public PagedModerationLogResponse getModerationHistory(
            String targetType,
            String actionType,
            int page,
            int size
    ) {
        ModerationTargetType parsedTarget = parseTargetType(targetType);
        ModerationActionType parsedAction = parseActionType(actionType);
        Pageable pageable = buildPageable(page, size);

        Page<ModerationLogResponse> logPage = moderationLogRepository
                .searchLogs(parsedTarget, parsedAction, pageable)
                .map(ModerationLogResponse::from);

        return PagedModerationLogResponse.from(logPage);
    }

    @Transactional(readOnly = true)
    public PagedModerationLogResponse getTargetModerationHistory(
            ModerationTargetType targetType,
            Long targetId,
            int page,
            int size
    ) {
        verifyTargetExists(targetType, targetId);
        Pageable pageable = buildPageable(page, size);

        Page<ModerationLogResponse> logPage = moderationLogRepository
                .findByTarget(targetType, targetId, pageable)
                .map(ModerationLogResponse::from);

        return PagedModerationLogResponse.from(logPage);
    }

    private void verifyTargetExists(ModerationTargetType targetType, Long targetId) {
        boolean exists = switch (targetType) {
            case USER -> userRepository.existsById(targetId);
            case IDEA -> ideaRepository.existsById(targetId);
            case EVALUATION -> evaluationRepository.existsById(targetId);
        };
        if (!exists) {
            throw new ResourceNotFoundException(targetType.name() + " record not found.");
        }
    }

    private AdminIdeaResponse toAdminIdeaResponse(Idea idea) {
        return evaluationRepository.findAggregateByIdeaId(idea.getId())
                .filter(agg -> agg.getEvaluationCount() > 0)
                .map(agg -> AdminIdeaResponse.from(
                        idea,
                        EvaluationService.roundAverage(agg.getAverageWeightedScore()),
                        agg.getEvaluationCount()
                ))
                .orElseGet(() -> AdminIdeaResponse.from(idea, null, 0L));
    }

    private Map<Long, EvaluationRepository.IdeaEvaluationAggregate> loadIdeaAggregates(List<Idea> ideas) {
        Map<Long, EvaluationRepository.IdeaEvaluationAggregate> map = new HashMap<>();
        if (ideas.isEmpty()) {
            return map;
        }
        List<Long> ideaIds = ideas.stream().map(Idea::getId).toList();
        List<EvaluationRepository.IdeaEvaluationAggregate> aggregates =
                evaluationRepository.findAggregatesByIdeaIds(ideaIds);
        if (aggregates != null) {
            for (EvaluationRepository.IdeaEvaluationAggregate agg : aggregates) {
                map.put(agg.getIdeaId(), agg);
            }
        }
        return map;
    }

    private void schedulePostCommitSessionExpiration(String targetEmail) {
        if (sessionRegistry == null || targetEmail == null) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()
                && TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    expireActiveSessionsForUser(targetEmail);
                }
            });
        } else {
            expireActiveSessionsForUser(targetEmail);
        }
    }

    private void expireActiveSessionsForUser(String targetEmail) {
        if (sessionRegistry == null || targetEmail == null) {
            return;
        }
        String normalizedTarget = targetEmail.trim().toLowerCase(Locale.ROOT);
        for (Object principal : sessionRegistry.getAllPrincipals()) {
            String principalName = extractPrincipalEmail(principal);
            if (principalName != null && principalName.equals(normalizedTarget)) {
                List<SessionInformation> sessions = sessionRegistry.getAllSessions(principal, false);
                for (SessionInformation sessionInfo : sessions) {
                    sessionInfo.expireNow();
                }
            }
        }
    }

    private String extractPrincipalEmail(Object principal) {
        if (principal instanceof UserDetails userDetails) {
            return userDetails.getUsername() != null
                    ? userDetails.getUsername().trim().toLowerCase(Locale.ROOT)
                    : null;
        }
        if (principal instanceof String s) {
            return s.trim().toLowerCase(Locale.ROOT);
        }
        return null;
    }

    private User findAuthenticatedAdmin(String email) {
        String normalizedEmail = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        User admin = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new UsernameNotFoundException("Authenticated administrator account not found."));
        if (admin.getRole() != Role.ADMIN) {
            throw new ModerationOperationForbiddenException("Administrator privileges are required.");
        }
        return admin;
    }

    private String normalizeReason(ModerationActionRequest request) {
        String trimmed = request != null && request.reason() != null ? request.reason().trim() : "";
        if (trimmed.length() < 5 || trimmed.length() > 500) {
            throw new IllegalArgumentException("Moderation reason must be between 5 and 500 characters.");
        }
        return trimmed;
    }

    private String normalizeKeyword(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return raw.trim();
    }

    private Pageable buildPageable(int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = size <= 0 ? DEFAULT_PAGE_SIZE : Math.min(size, MAX_PAGE_SIZE);
        return PageRequest.of(safePage, safeSize);
    }

    private AccountStatus parseAccountStatus(String status) {
        if (status == null || status.isBlank() || "ALL".equalsIgnoreCase(status.trim())) {
            return null;
        }
        try {
            return AccountStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid account status filter.");
        }
    }

    private ModerationStatus parseModerationStatus(String status) {
        if (status == null || status.isBlank() || "ALL".equalsIgnoreCase(status.trim())) {
            return null;
        }
        try {
            return ModerationStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid moderation status filter.");
        }
    }

    private ModerationTargetType parseTargetType(String targetType) {
        if (targetType == null || targetType.isBlank() || "ALL".equalsIgnoreCase(targetType.trim())) {
            return null;
        }
        try {
            return ModerationTargetType.valueOf(targetType.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid moderation target type filter.");
        }
    }

    private ModerationActionType parseActionType(String actionType) {
        if (actionType == null || actionType.isBlank() || "ALL".equalsIgnoreCase(actionType.trim())) {
            return null;
        }
        try {
            return ModerationActionType.valueOf(actionType.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid moderation action type filter.");
        }
    }
}
