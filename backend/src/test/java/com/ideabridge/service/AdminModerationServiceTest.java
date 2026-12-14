package com.ideabridge.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ideabridge.dto.ModerationActionRequest;
import com.ideabridge.entity.AccountStatus;
import com.ideabridge.entity.Evaluation;
import com.ideabridge.entity.Idea;
import com.ideabridge.entity.ModerationLog;
import com.ideabridge.entity.ModerationStatus;
import com.ideabridge.entity.Role;
import com.ideabridge.entity.User;
import com.ideabridge.repository.EvaluationRepository;
import com.ideabridge.repository.IdeaRepository;
import com.ideabridge.repository.ModerationLogRepository;
import com.ideabridge.repository.UserRepository;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.hibernate.annotations.Immutable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.CrudRepository;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

class AdminModerationServiceTest {

    private UserRepository userRepository;
    private IdeaRepository ideaRepository;
    private EvaluationRepository evaluationRepository;
    private ModerationLogRepository moderationLogRepository;
    private SessionRegistry sessionRegistry;
    private AdminModerationService service;

    private User admin;
    private User normalUser;
    private Idea idea;
    private Evaluation evaluation;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        ideaRepository = mock(IdeaRepository.class);
        evaluationRepository = mock(EvaluationRepository.class);
        moderationLogRepository = mock(ModerationLogRepository.class);
        sessionRegistry = mock(SessionRegistry.class);

        @SuppressWarnings("unchecked")
        ObjectProvider<SessionRegistry> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(sessionRegistry);

        service = new AdminModerationService(
                userRepository,
                ideaRepository,
                evaluationRepository,
                moderationLogRepository,
                provider
        );

        admin = new User("Admin One", "admin@example.com", "$2a$10$h", Role.ADMIN);
        admin.setId(1L);

        normalUser = new User("Regular User", "user@example.com", "$2a$10$h2", Role.USER);
        normalUser.setId(2L);

        idea = new Idea(normalUser, "Idea Title", "Desc text here", "Prob text", "Sol text", "Technology", "Impact");
        idea.setId(10L);

        evaluation = new Evaluation(idea, normalUser, 8, 8, 8, 8, new BigDecimal("8.00"), "Feedback text");
        evaluation.setId(20L);

        when(userRepository.findByEmailIgnoreCase("admin@example.com")).thenReturn(Optional.of(admin));
    }

    @Test
    void blockingUserExpiresActiveSessionAndWritesAuditLog() {
        when(userRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(normalUser));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(ideaRepository.countByUserId(2L)).thenReturn(1L);
        when(evaluationRepository.countByEvaluatorId(2L)).thenReturn(0L);

        SessionInformation activeSession = new SessionInformation("user@example.com", "sess-123", new Date());
        when(sessionRegistry.getAllPrincipals()).thenReturn(List.of("user@example.com"));
        when(sessionRegistry.getAllSessions("user@example.com", false)).thenReturn(List.of(activeSession));

        var result = service.blockUser(2L, new ModerationActionRequest("Spam account abuse."), "admin@example.com");

        assertThat(result.accountStatus()).isEqualTo("BLOCKED");
        assertThat(activeSession.isExpired()).isTrue();
        verify(moderationLogRepository).save(any(ModerationLog.class));
    }

    @Test
    void rejectsDuplicateBlockAndDuplicateHideWithoutWritingAuditLog() {
        normalUser.setAccountStatus(AccountStatus.BLOCKED);
        when(userRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(normalUser));

        assertThatThrownBy(() -> service.blockUser(
                2L,
                new ModerationActionRequest("Already blocked test reason"),
                "admin@example.com"
        )).isInstanceOf(ModerationConflictException.class);

        idea.setModerationStatus(ModerationStatus.HIDDEN);
        when(ideaRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(idea));

        assertThatThrownBy(() -> service.hideIdea(
                10L,
                new ModerationActionRequest("Already hidden idea reason"),
                "admin@example.com"
        )).isInstanceOf(ModerationConflictException.class);

        evaluation.setModerationStatus(ModerationStatus.HIDDEN);
        when(evaluationRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(evaluation));

        assertThatThrownBy(() -> service.hideEvaluation(
                20L,
                new ModerationActionRequest("Already hidden eval reason"),
                "admin@example.com"
        )).isInstanceOf(ModerationConflictException.class);

        verify(moderationLogRepository, never()).save(any(ModerationLog.class));
    }

    @Test
    void rejectsShortModerationReasonWithoutModifyingTarget() {
        assertThatThrownBy(() -> service.hideIdea(10L, new ModerationActionRequest("no"), "admin@example.com"))
                .isInstanceOf(IllegalArgumentException.class);
        verify(ideaRepository, never()).save(any(Idea.class));
        verify(moderationLogRepository, never()).save(any(ModerationLog.class));
    }

    @Test
    void moderationLogRepositoryIsStrictlyAppendOnlyAndEntityIsImmutable() {
        assertThat(ModerationLog.class.isAnnotationPresent(Immutable.class)).isTrue();
        assertThat(JpaRepository.class.isAssignableFrom(ModerationLogRepository.class)).isFalse();
        assertThat(CrudRepository.class.isAssignableFrom(ModerationLogRepository.class)).isFalse();

        Set<String> methodNames = Arrays.stream(ModerationLogRepository.class.getMethods())
                .map(Method::getName)
                .collect(Collectors.toSet());

        assertThat(methodNames).containsExactlyInAnyOrder(
                "save",
                "existsByTargetTypeAndTargetId",
                "searchLogs",
                "findByTarget",
                "findRecentLogs"
        );
        assertThat(methodNames).doesNotContain(
                "delete",
                "deleteById",
                "deleteAll",
                "deleteAllById",
                "deleteInBatch",
                "deleteAllInBatch",
                "saveAndFlush",
                "saveAll"
        );
    }

    @Test
    void blockingUserDefersSessionExpirationUntilTransactionCommits() {
        when(userRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(normalUser));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(ideaRepository.countByUserId(2L)).thenReturn(1L);
        when(evaluationRepository.countByEvaluatorId(2L)).thenReturn(0L);

        SessionInformation activeSession = new SessionInformation("user@example.com", "sess-commit", new Date());
        when(sessionRegistry.getAllPrincipals()).thenReturn(List.of("user@example.com"));
        when(sessionRegistry.getAllSessions("user@example.com", false)).thenReturn(List.of(activeSession));

        TransactionSynchronizationManager.initSynchronization();
        TransactionSynchronizationManager.setActualTransactionActive(true);
        try {
            service.blockUser(2L, new ModerationActionRequest("Confirmed abuse violation."), "admin@example.com");

            // Before DB transaction commits, session must NOT be expired yet
            assertThat(activeSession.isExpired()).isFalse();

            // Simulate Spring transaction commit
            for (TransactionSynchronization sync : TransactionSynchronizationManager.getSynchronizations()) {
                sync.afterCommit();
            }

            assertThat(activeSession.isExpired()).isTrue();
        } finally {
            TransactionSynchronizationManager.clear();
        }
    }

    @Test
    void blockingUserDoesNotExpireSessionWhenTransactionRollsBack() {
        when(userRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(normalUser));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(ideaRepository.countByUserId(2L)).thenReturn(1L);
        when(evaluationRepository.countByEvaluatorId(2L)).thenReturn(0L);

        SessionInformation activeSession = new SessionInformation("user@example.com", "sess-rollback", new Date());
        when(sessionRegistry.getAllPrincipals()).thenReturn(List.of("user@example.com"));
        when(sessionRegistry.getAllSessions("user@example.com", false)).thenReturn(List.of(activeSession));

        TransactionSynchronizationManager.initSynchronization();
        TransactionSynchronizationManager.setActualTransactionActive(true);
        try {
            service.blockUser(2L, new ModerationActionRequest("Rollback scenario test."), "admin@example.com");

            // Simulate Spring transaction rollback (afterCompletion without afterCommit)
            for (TransactionSynchronization sync : TransactionSynchronizationManager.getSynchronizations()) {
                sync.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);
            }

            assertThat(activeSession.isExpired()).isFalse();
        } finally {
            TransactionSynchronizationManager.clear();
        }
    }
}
