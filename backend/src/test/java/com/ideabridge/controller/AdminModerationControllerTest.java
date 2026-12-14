package com.ideabridge.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminModerationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private IdeaRepository ideaRepository;

    @MockitoBean
    private EvaluationRepository evaluationRepository;

    @MockitoBean
    private ModerationLogRepository moderationLogRepository;

    private Map<Long, User> usersById;
    private Map<String, User> usersByEmail;
    private Map<Long, Idea> ideasById;
    private Map<Long, Evaluation> evalsById;
    private List<ModerationLog> auditLogs;
    private AtomicLong logIdSeq;

    private User admin;
    private User secondAdmin;
    private User alice;
    private User bob;
    private User charlie;
    private Idea aliceIdea;
    private Evaluation bobEval;
    private Evaluation charlieEval;

    @BeforeEach
    void setUp() {
        usersById = new ConcurrentHashMap<>();
        usersByEmail = new ConcurrentHashMap<>();
        ideasById = new ConcurrentHashMap<>();
        evalsById = new ConcurrentHashMap<>();
        auditLogs = new ArrayList<>();
        logIdSeq = new AtomicLong(1);

        String encodedPw = passwordEncoder.encode("StrongPass123!");

        admin = new User("Platform Admin", "admin@example.com", encodedPw, Role.ADMIN);
        admin.setId(9101L);
        admin.setCreatedAt(Instant.parse("2026-12-01T08:00:00Z"));

        secondAdmin = new User("Second Admin", "admin2@example.com", encodedPw, Role.ADMIN);
        secondAdmin.setId(9102L);
        secondAdmin.setCreatedAt(Instant.parse("2026-12-01T09:00:00Z"));

        alice = new User("Alice Owner", "alice@example.com", encodedPw, Role.USER);
        alice.setId(9103L);
        alice.setCreatedAt(Instant.parse("2026-12-02T10:00:00Z"));

        bob = new User("Bob Evaluator", "bob@example.com", encodedPw, Role.USER);
        bob.setId(9104L);
        bob.setCreatedAt(Instant.parse("2026-12-03T11:00:00Z"));

        charlie = new User("Charlie Reviewer", "charlie@example.com", encodedPw, Role.USER);
        charlie.setId(9105L);
        charlie.setCreatedAt(Instant.parse("2026-12-04T12:00:00Z"));

        for (User u : List.of(admin, secondAdmin, alice, bob, charlie)) {
            usersById.put(u.getId(), u);
            usersByEmail.put(u.getEmail().toLowerCase(Locale.ROOT), u);
        }

        aliceIdea = new Idea(
                alice,
                "Solar Microgrid Optimizer",
                "Optimizes neighborhood solar storage sharing automatically.",
                "Excess daytime solar power is wasted without local load balancing.",
                "Deploy lightweight edge controllers scheduling community battery charge cycles.",
                "Environment",
                "Cuts peak grid electricity demand by 30%."
        );
        aliceIdea.setId(401L);
        aliceIdea.setCreatedAt(Instant.parse("2026-12-04T14:00:00Z"));
        aliceIdea.setUpdatedAt(Instant.parse("2026-12-04T14:00:00Z"));
        ideasById.put(aliceIdea.getId(), aliceIdea);

        // Bob weighted score = 10*0.30 + 10*0.25 + 10*0.25 + 10*0.20 = 10.00
        bobEval = new Evaluation(
                aliceIdea,
                bob,
                10, 10, 10, 10,
                new BigDecimal("10.00"),
                "Excellent engineering detail and realistic deployment roadmap."
        );
        bobEval.setId(601L);
        bobEval.setCreatedAt(Instant.parse("2026-12-05T10:00:00Z"));

        // Charlie weighted score = 4*0.30 + 4*0.25 + 4*0.25 + 4*0.20 = 4.00
        charlieEval = new Evaluation(
                aliceIdea,
                charlie,
                4, 4, 4, 4,
                new BigDecimal("4.00"),
                "Inappropriate hostile comment violating community guidelines."
        );
        charlieEval.setId(602L);
        charlieEval.setCreatedAt(Instant.parse("2026-12-05T12:00:00Z"));

        evalsById.put(bobEval.getId(), bobEval);
        evalsById.put(charlieEval.getId(), charlieEval);

        wireRepositories();
    }

    private void wireRepositories() {
        when(userRepository.findByEmailIgnoreCase(anyString())).thenAnswer(inv -> {
            String email = inv.getArgument(0, String.class).toLowerCase(Locale.ROOT);
            return Optional.ofNullable(usersByEmail.get(email));
        });
        when(userRepository.findAccountStatusByEmailIgnoreCase(anyString())).thenAnswer(inv -> {
            String email = inv.getArgument(0, String.class).toLowerCase(Locale.ROOT);
            User found = usersByEmail.get(email);
            return found != null ? Optional.of(found.getAccountStatus()) : Optional.empty();
        });
        when(userRepository.findByIdForUpdate(anyLong())).thenAnswer(inv ->
                Optional.ofNullable(usersById.get(inv.getArgument(0, Long.class))));
        when(userRepository.existsById(anyLong())).thenAnswer(inv ->
                usersById.containsKey(inv.getArgument(0, Long.class)));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            usersById.put(u.getId(), u);
            usersByEmail.put(u.getEmail().toLowerCase(Locale.ROOT), u);
            return u;
        });
        when(userRepository.count()).thenAnswer(inv -> (long) usersById.size());
        when(userRepository.countByAccountStatus(any(AccountStatus.class))).thenAnswer(inv -> {
            AccountStatus st = inv.getArgument(0);
            return usersById.values().stream().filter(u -> u.getAccountStatus() == st).count();
        });
        when(userRepository.findTop5ByOrderByCreatedAtDescIdDesc()).thenAnswer(inv ->
                usersById.values().stream()
                        .sorted(Comparator.comparing(User::getId).reversed())
                        .limit(5)
                        .toList());
        when(userRepository.searchUsersForAdmin(any(), any(), any(Pageable.class))).thenAnswer(inv -> {
            Pageable pageable = inv.getArgument(2);
            List<User> list = new ArrayList<>(usersById.values());
            return new PageImpl<>(list, pageable, list.size());
        });

        when(ideaRepository.findById(anyLong())).thenAnswer(inv ->
                Optional.ofNullable(ideasById.get(inv.getArgument(0, Long.class))));
        when(ideaRepository.findByIdForUpdate(anyLong())).thenAnswer(inv ->
                Optional.ofNullable(ideasById.get(inv.getArgument(0, Long.class))));
        when(ideaRepository.existsById(anyLong())).thenAnswer(inv ->
                ideasById.containsKey(inv.getArgument(0, Long.class)));
        when(ideaRepository.save(any(Idea.class))).thenAnswer(inv -> {
            Idea i = inv.getArgument(0);
            ideasById.put(i.getId(), i);
            return i;
        });
        when(ideaRepository.count()).thenAnswer(inv -> (long) ideasById.size());
        when(ideaRepository.countByUserId(anyLong())).thenAnswer(inv -> {
            Long uid = inv.getArgument(0);
            return ideasById.values().stream().filter(i -> i.getUser().getId().equals(uid)).count();
        });
        when(ideaRepository.countByModerationStatus(any(ModerationStatus.class))).thenAnswer(inv -> {
            ModerationStatus st = inv.getArgument(0);
            return ideasById.values().stream().filter(i -> i.getModerationStatus() == st).count();
        });
        when(ideaRepository.findByUserIdOrderByCreatedAtDesc(anyLong())).thenAnswer(inv -> {
            Long uid = inv.getArgument(0);
            return ideasById.values().stream().filter(i -> i.getUser().getId().equals(uid)).toList();
        });
        when(ideaRepository.findTop5ByOrderByCreatedAtDescIdDesc()).thenAnswer(inv ->
                new ArrayList<>(ideasById.values()));
        when(ideaRepository.findCategoryDistribution()).thenReturn(List.of());
        when(ideaRepository.countIdeasByUserIds(anyList())).thenReturn(List.of());
        when(ideaRepository.searchPublicIdeas(any(), any(), any(Pageable.class))).thenAnswer(inv -> {
            Pageable pageable = inv.getArgument(2);
            List<Idea> visible = ideasById.values().stream()
                    .filter(i -> i.getModerationStatus() == ModerationStatus.VISIBLE)
                    .toList();
            return new PageImpl<>(visible, pageable, visible.size());
        });
        when(ideaRepository.searchIdeasForAdmin(any(), any(), any(), any(Pageable.class))).thenAnswer(inv -> {
            Pageable pageable = inv.getArgument(3);
            List<Idea> all = new ArrayList<>(ideasById.values());
            return new PageImpl<>(all, pageable, all.size());
        });

        when(evaluationRepository.findByIdForUpdate(anyLong())).thenAnswer(inv ->
                Optional.ofNullable(evalsById.get(inv.getArgument(0, Long.class))));
        when(evaluationRepository.existsById(anyLong())).thenAnswer(inv ->
                evalsById.containsKey(inv.getArgument(0, Long.class)));
        when(evaluationRepository.existsByIdeaId(anyLong())).thenAnswer(inv -> {
            Long ideaId = inv.getArgument(0);
            return evalsById.values().stream().anyMatch(e -> e.getIdea().getId().equals(ideaId));
        });
        when(evaluationRepository.existsByIdeaIdAndEvaluatorId(anyLong(), anyLong())).thenAnswer(inv -> {
            Long ideaId = inv.getArgument(0);
            Long evalId = inv.getArgument(1);
            return evalsById.values().stream().anyMatch(e ->
                    e.getIdea().getId().equals(ideaId) && e.getEvaluator().getId().equals(evalId));
        });
        when(evaluationRepository.countByEvaluatorId(anyLong())).thenAnswer(inv -> {
            Long uid = inv.getArgument(0);
            return evalsById.values().stream().filter(e -> e.getEvaluator().getId().equals(uid)).count();
        });
        when(evaluationRepository.countByModerationStatus(any(ModerationStatus.class))).thenAnswer(inv -> {
            ModerationStatus st = inv.getArgument(0);
            return evalsById.values().stream().filter(e -> e.getModerationStatus() == st).count();
        });
        when(evaluationRepository.countEvaluationsByEvaluatorIds(anyList())).thenReturn(List.of());
        when(evaluationRepository.save(any(Evaluation.class))).thenAnswer(inv -> {
            Evaluation e = inv.getArgument(0);
            evalsById.put(e.getId(), e);
            return e;
        });
        when(evaluationRepository.findAggregateByIdeaId(anyLong())).thenAnswer(inv ->
                buildVisibleAggregate(inv.getArgument(0, Long.class)));
        when(evaluationRepository.findAggregatesByIdeaIds(anyList())).thenAnswer(inv -> {
            List<Long> ids = inv.getArgument(0);
            List<EvaluationRepository.IdeaEvaluationAggregate> res = new ArrayList<>();
            for (Long id : ids) {
                buildVisibleAggregate(id).ifPresent(res::add);
            }
            return res;
        });
        when(evaluationRepository.findByIdeaIdAndModerationStatusOrderByCreatedAtDescIdDesc(
                anyLong(), any(ModerationStatus.class), any(Pageable.class)
        )).thenAnswer(inv -> {
            Long ideaId = inv.getArgument(0);
            ModerationStatus st = inv.getArgument(1);
            Pageable pageable = inv.getArgument(2);
            List<Evaluation> matching = evalsById.values().stream()
                    .filter(e -> e.getIdea().getId().equals(ideaId) && e.getModerationStatus() == st)
                    .toList();
            return new PageImpl<>(matching, pageable, matching.size());
        });
        when(evaluationRepository.findPlatformVisibleAggregate()).thenAnswer(inv -> {
            List<Evaluation> visible = evalsById.values().stream()
                    .filter(e -> e.getModerationStatus() == ModerationStatus.VISIBLE
                            && e.getIdea().getModerationStatus() == ModerationStatus.VISIBLE)
                    .toList();
            double avg = visible.stream().mapToDouble(e -> e.getWeightedScore().doubleValue()).average().orElse(0.0);
            return new EvaluationRepository.PlatformEvaluationAggregate() {
                @Override
                public long getVisibleEvaluationCount() {
                    return visible.size();
                }

                @Override
                public Number getAverageWeightedScore() {
                    return visible.isEmpty() ? null : avg;
                }
            };
        });
        when(evaluationRepository.searchEvaluationsForAdmin(any(), any(), anyBoolean(), any(Pageable.class)))
                .thenAnswer(inv -> {
                    Pageable pageable = inv.getArgument(3);
                    List<Evaluation> all = new ArrayList<>(evalsById.values());
                    return new PageImpl<>(all, pageable, all.size());
                });

        when(moderationLogRepository.save(any(ModerationLog.class))).thenAnswer(inv -> {
            ModerationLog log = inv.getArgument(0);
            auditLogs.add(log);
            return log;
        });
        when(moderationLogRepository.existsByTargetTypeAndTargetId(any(ModerationTargetType.class), anyLong()))
                .thenAnswer(inv -> {
                    ModerationTargetType tt = inv.getArgument(0);
                    Long tid = inv.getArgument(1);
                    return auditLogs.stream().anyMatch(l -> l.getTargetType() == tt && l.getTargetId().equals(tid));
                });
        when(moderationLogRepository.findRecentLogs(any(Pageable.class))).thenAnswer(inv -> auditLogs);
        when(moderationLogRepository.searchLogs(any(), any(), any(Pageable.class))).thenAnswer(inv -> {
            Pageable pageable = inv.getArgument(2);
            return new PageImpl<>(auditLogs, pageable, auditLogs.size());
        });
        when(moderationLogRepository.findByTarget(any(ModerationTargetType.class), anyLong(), any(Pageable.class)))
                .thenAnswer(inv -> {
                    ModerationTargetType tt = inv.getArgument(0);
                    Long tid = inv.getArgument(1);
                    Pageable pageable = inv.getArgument(2);
                    List<ModerationLog> matching = auditLogs.stream()
                            .filter(l -> l.getTargetType() == tt && l.getTargetId().equals(tid))
                            .toList();
                    return new PageImpl<>(matching, pageable, matching.size());
                });
    }

    private Optional<EvaluationRepository.IdeaEvaluationAggregate> buildVisibleAggregate(Long ideaId) {
        List<Evaluation> matching = evalsById.values().stream()
                .filter(e -> e.getIdea().getId().equals(ideaId) && e.getModerationStatus() == ModerationStatus.VISIBLE)
                .toList();
        if (matching.isEmpty()) {
            return Optional.empty();
        }
        double avgWeighted = matching.stream().mapToDouble(e -> e.getWeightedScore().doubleValue()).average().orElse(0);
        double avgO = matching.stream().mapToDouble(Evaluation::getOriginalityScore).average().orElse(0);
        double avgF = matching.stream().mapToDouble(Evaluation::getFeasibilityScore).average().orElse(0);
        double avgU = matching.stream().mapToDouble(Evaluation::getUsefulnessScore).average().orElse(0);
        double avgI = matching.stream().mapToDouble(Evaluation::getImpactScore).average().orElse(0);

        return Optional.of(new EvaluationRepository.IdeaEvaluationAggregate() {
            @Override public Long getIdeaId() { return ideaId; }
            @Override public long getEvaluationCount() { return matching.size(); }
            @Override public Number getAverageWeightedScore() { return avgWeighted; }
            @Override public Number getAverageOriginality() { return avgO; }
            @Override public Number getAverageFeasibility() { return avgF; }
            @Override public Number getAverageUsefulness() { return avgU; }
            @Override public Number getAverageImpact() { return avgI; }
        });
    }

    @Test
    void enforcesRoleAdminOnApiAndAdminDashboardPage() throws Exception {
        // Guests receive 401
        mockMvc.perform(get("/api/admin/overview")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/users")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/ideas")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/evaluations")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/moderation-history")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/admin-dashboard.html")).andExpect(status().isUnauthorized());

        // Normal ROLE_USER receives 403
        mockMvc.perform(get("/api/admin/overview").with(user("alice@example.com").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/admin-dashboard.html").with(user("alice@example.com").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/admin/users/9104/block")
                        .with(user("alice@example.com").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Unauthorized attempt\"}"))
                .andExpect(status().isForbidden());

        // ROLE_ADMIN receives 200
        mockMvc.perform(get("/api/admin/overview").with(user("admin@example.com").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.metrics.totalUsers").value(5))
                .andExpect(jsonPath("$.metrics.totalVisibleEvaluations").value(2))
                .andExpect(jsonPath("$.metrics.averagePlatformWeightedScore").value(7.00));
        mockMvc.perform(get("/admin-dashboard.html").with(user("admin@example.com").roles("ADMIN")))
                .andExpect(status().isOk());

        // CSRF enforced on state-changing admin POST
        mockMvc.perform(post("/api/admin/users/9104/block")
                        .with(user("admin@example.com").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Missing CSRF token test\"}"))
                .andExpect(status().isForbidden());

        // Audit log cannot be deleted or updated through APIs
        mockMvc.perform(delete("/api/admin/moderation-history")
                        .with(user("admin@example.com").roles("ADMIN"))
                        .with(csrf()))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    void userBlockingInvalidatesSessionRejectsLoginAndSupportsUnblocking() throws Exception {
        // Bob logs in and establishes an active session
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"bob@example.com\",\"password\":\"StrongPass123!\"}"))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession bobSession = (MockHttpSession) loginResult.getRequest().getSession(false);
        assertThat(bobSession).isNotNull();

        // Bob can access /api/auth/me before blocking
        mockMvc.perform(get("/api/auth/me").session(bobSession))
                .andExpect(status().isOk());

        // Admin cannot block self or another admin (zero audit entries written)
        mockMvc.perform(post("/api/admin/users/9101/block")
                        .with(user("admin@example.com").roles("ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Attempting to block myself\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/admin/users/9102/block")
                        .with(user("admin@example.com").roles("ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Attempting to block peer admin\"}"))
                .andExpect(status().isForbidden());
        assertThat(auditLogs).isEmpty();

        // Admin blocks Bob with mandatory reason
        mockMvc.perform(post("/api/admin/users/9104/block")
                        .with(user("admin@example.com").roles("ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Repeated policy violations in comments.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountStatus").value("BLOCKED"));

        assertThat(auditLogs).hasSize(1);
        assertThat(auditLogs.get(0).getActionType()).isEqualTo(ModerationActionType.BLOCK_USER);

        // Bob's existing active session is immediately rejected with 403 and invalidated
        mockMvc.perform(get("/api/auth/me").session(bobSession))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Your account has been restricted by an administrator."));

        // Wrong password on blocked account still gets 401 (no account enumeration)
        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"bob@example.com\",\"password\":\"WrongPassword!\"}"))
                .andExpect(status().isUnauthorized());

        // Valid password on blocked account receives clear 403 blocked-account response
        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"bob@example.com\",\"password\":\"StrongPass123!\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Your account has been restricted by an administrator."));

        // Admin unblocks Bob
        mockMvc.perform(post("/api/admin/users/9104/unblock")
                        .with(user("admin@example.com").roles("ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Appeal approved after review.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountStatus").value("ACTIVE"));

        assertThat(auditLogs).hasSize(2);
        assertThat(auditLogs.get(1).getActionType()).isEqualTo(ModerationActionType.UNBLOCK_USER);

        // Bob can now log in again
        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"bob@example.com\",\"password\":\"StrongPass123!\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void evaluationModerationPreservesPrivacyUpdatesScoresRejectsReplacementAndRestores() throws Exception {
        // Admin evaluation list NEVER exposes evaluator names, emails, or IDs
        MvcResult listRes = mockMvc.perform(get("/api/admin/evaluations")
                        .with(user("admin@example.com").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andReturn();
        String listBody = listRes.getResponse().getContentAsString();
        assertThat(listBody).doesNotContain("Bob Evaluator");
        assertThat(listBody).doesNotContain("bob@example.com");
        assertThat(listBody).doesNotContain("9104");
        assertThat(listBody).doesNotContain("Charlie Reviewer");
        assertThat(listBody).doesNotContain("charlie@example.com");
        assertThat(listBody).doesNotContain("9105");

        // Before hiding: average of 10.00 and 4.00 = 7.00, count = 2
        mockMvc.perform(get("/api/ideas/401/evaluations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.evaluationCount").value(2))
                .andExpect(jsonPath("$.averageWeightedScore").value(7.00));

        // Admin hides Charlie's evaluation (602)
        mockMvc.perform(post("/api/admin/evaluations/602/hide")
                        .with(user("admin@example.com").roles("ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Abusive language violating guidelines.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.moderationStatus").value("HIDDEN"));

        // Public summary immediately updates: count = 1, average = 10.00
        mockMvc.perform(get("/api/ideas/401/evaluations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.evaluationCount").value(1))
                .andExpect(jsonPath("$.averageWeightedScore").value(10.00));

        // Owner feedback excludes hidden evaluation
        mockMvc.perform(get("/api/ideas/401/evaluations/feedback")
                        .with(user("alice@example.com").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].feedback")
                        .value("Excellent engineering detail and realistic deployment roadmap."));

        // Charlie CANNOT submit a replacement evaluation (unique constraint preserved)
        mockMvc.perform(post("/api/ideas/401/evaluations")
                        .with(user("charlie@example.com").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"originalityScore\":8,\"feasibilityScore\":8,\"usefulnessScore\":8,\"impactScore\":8,\"feedback\":\"Replacement attempt\"}"))
                .andExpect(status().isConflict());

        // Admin restores evaluation 602 -> original score (7.00) and count (2) return
        mockMvc.perform(post("/api/admin/evaluations/602/restore")
                        .with(user("admin@example.com").roles("ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Re-evaluated and approved for restoration.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.moderationStatus").value("VISIBLE"));

        mockMvc.perform(get("/api/ideas/401/evaluations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.evaluationCount").value(2))
                .andExpect(jsonPath("$.averageWeightedScore").value(7.00));
    }

    @Test
    void ideaModerationHidesFromPublicBlocksOwnerEditDeleteAndRestores() throws Exception {
        // Admin hides Alice's idea 401
        mockMvc.perform(post("/api/admin/ideas/401/hide")
                        .with(user("admin@example.com").roles("ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Contains unverified misleading claims.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.moderationStatus").value("HIDDEN"));

        // Excluded from public Explore & direct public detail (404)
        mockMvc.perform(get("/api/ideas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
        mockMvc.perform(get("/api/ideas/401"))
                .andExpect(status().isNotFound());

        // Owner still sees it in My Ideas with HIDDEN status
        mockMvc.perform(get("/api/ideas/my").with(user("alice@example.com").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].moderationStatus").value("HIDDEN"));

        // Owner cannot edit or delete while hidden (409 Conflict)
        String updateJson = """
                {
                  "title": "Updated Solar Microgrid",
                  "description": "Updated description of at least ten characters.",
                  "problemStatement": "Updated problem statement text here.",
                  "proposedSolution": "Updated proposed solution text here.",
                  "category": "Environment",
                  "expectedImpact": "Updated expected impact text here."
                }
                """;
        mockMvc.perform(put("/api/ideas/401")
                        .with(user("alice@example.com").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson))
                .andExpect(status().isConflict());

        mockMvc.perform(delete("/api/ideas/401")
                        .with(user("alice@example.com").roles("USER"))
                        .with(csrf())
                )
                .andExpect(status().isConflict());

        // Admin restores idea 401 -> public discovery and owner edit restored
        mockMvc.perform(post("/api/admin/ideas/401/restore")
                        .with(user("admin@example.com").roles("ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Verified and cleared for public listing.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.moderationStatus").value("VISIBLE"));

        mockMvc.perform(get("/api/ideas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));
        mockMvc.perform(put("/api/ideas/401")
                        .with(user("alice@example.com").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated Solar Microgrid"));

        // Even with zero evaluations, a restored idea with moderation history cannot be deleted by owner
        evalsById.clear();
        mockMvc.perform(delete("/api/ideas/401")
                        .with(user("alice@example.com").roles("USER"))
                        .with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("This idea cannot be deleted because it has moderation history."));
    }
}
