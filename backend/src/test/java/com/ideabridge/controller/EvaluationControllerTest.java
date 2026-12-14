package com.ideabridge.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ideabridge.entity.Evaluation;
import com.ideabridge.entity.Idea;
import com.ideabridge.entity.ModerationStatus;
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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EvaluationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private IdeaRepository ideaRepository;

    @MockitoBean
    private EvaluationRepository evaluationRepository;

    @MockitoBean
    private ModerationLogRepository moderationLogRepository;

    private Map<String, User> usersByEmail;
    private Map<Long, Idea> ideasById;
    private List<Evaluation> evaluations;
    private AtomicLong evalIdSeq;

    private User alice;
    private User bob;
    private User charlie;
    private Idea aliceIdea;

    @BeforeEach
    void setUp() {
        usersByEmail = new ConcurrentHashMap<>();
        ideasById = new ConcurrentHashMap<>();
        evaluations = new ArrayList<>();
        evalIdSeq = new AtomicLong(1);

        alice = new User("Alice Owner", "alice@example.com", "$2a$10$hashA", Role.USER);
        alice.setId(8801L);
        bob = new User("Bob Reviewer", "bob@example.com", "$2a$10$hashB", Role.USER);
        bob.setId(8802L);
        charlie = new User("Charlie Peer", "charlie@example.com", "$2a$10$hashC", Role.USER);
        charlie.setId(8803L);

        usersByEmail.put(alice.getEmail(), alice);
        usersByEmail.put(bob.getEmail(), bob);
        usersByEmail.put(charlie.getEmail(), charlie);

        aliceIdea = new Idea(
                alice,
                "Smart Campus Water Monitor",
                "Monitors campus tank levels and prevents overflow.",
                "Tanks overflow daily wasting clean water.",
                "Install ultrasonic sensors connected to an alert dashboard.",
                "Environment",
                "Saves thousands of liters of water every month."
        );
        aliceIdea.setId(1L);
        aliceIdea.setCreatedAt(Instant.now());
        aliceIdea.setUpdatedAt(Instant.now());
        ideasById.put(1L, aliceIdea);

        when(userRepository.findByEmailIgnoreCase(anyString())).thenAnswer(inv -> {
            String email = inv.getArgument(0, String.class).toLowerCase(Locale.ROOT);
            return Optional.ofNullable(usersByEmail.get(email));
        });

        when(ideaRepository.findById(anyLong())).thenAnswer(inv -> Optional.ofNullable(ideasById.get(inv.getArgument(0, Long.class))));
        when(ideaRepository.existsById(anyLong())).thenAnswer(inv -> ideasById.containsKey(inv.getArgument(0, Long.class)));

        when(evaluationRepository.existsByIdeaIdAndEvaluatorId(anyLong(), anyLong())).thenAnswer(inv -> {
            Long ideaId = inv.getArgument(0, Long.class);
            Long evaluatorId = inv.getArgument(1, Long.class);
            return evaluations.stream().anyMatch(e ->
                    e.getIdea().getId().equals(ideaId) && e.getEvaluator().getId().equals(evaluatorId));
        });

        when(evaluationRepository.saveAndFlush(any(Evaluation.class))).thenAnswer(inv -> {
            Evaluation eval = inv.getArgument(0);
            eval.setId(evalIdSeq.getAndIncrement());
            eval.setCreatedAt(Instant.now());
            evaluations.add(eval);
            return eval;
        });

        when(evaluationRepository.findAggregateByIdeaId(anyLong())).thenAnswer(inv -> {
            Long ideaId = inv.getArgument(0, Long.class);
            return buildAggregate(ideaId);
        });

        when(evaluationRepository.findByIdeaIdAndModerationStatusOrderByCreatedAtDescIdDesc(
                anyLong(),
                any(ModerationStatus.class),
                any(Pageable.class)
        )).thenAnswer(inv -> {
            Long ideaId = inv.getArgument(0, Long.class);
            ModerationStatus status = inv.getArgument(1, ModerationStatus.class);
            Pageable pageable = inv.getArgument(2);
            List<Evaluation> matching = evaluations.stream()
                    .filter(e -> e.getIdea().getId().equals(ideaId) && e.getModerationStatus() == status)
                    .sorted(Comparator.comparing(Evaluation::getId).reversed())
                    .toList();
            int start = (int) Math.min(pageable.getOffset(), matching.size());
            int end = Math.min(start + pageable.getPageSize(), matching.size());
            return new PageImpl<>(matching.subList(start, end), pageable, matching.size());
        });
    }

    private Optional<EvaluationRepository.IdeaEvaluationAggregate> buildAggregate(Long ideaId) {
        List<Evaluation> list = evaluations.stream()
                .filter(e -> e.getIdea().getId().equals(ideaId))
                .toList();
        if (list.isEmpty()) {
            return Optional.empty();
        }
        long count = list.size();
        double avgWeighted = list.stream().map(Evaluation::getWeightedScore).mapToDouble(BigDecimal::doubleValue).average().orElse(0.0);
        double avgOrig = list.stream().mapToInt(Evaluation::getOriginalityScore).average().orElse(0.0);
        double avgFeas = list.stream().mapToInt(Evaluation::getFeasibilityScore).average().orElse(0.0);
        double avgUse = list.stream().mapToInt(Evaluation::getUsefulnessScore).average().orElse(0.0);
        double avgImp = list.stream().mapToInt(Evaluation::getImpactScore).average().orElse(0.0);

        return Optional.of(new EvaluationRepository.IdeaEvaluationAggregate() {
            @Override public Long getIdeaId() { return ideaId; }
            @Override public long getEvaluationCount() { return count; }
            @Override public Number getAverageWeightedScore() { return avgWeighted; }
            @Override public Number getAverageOriginality() { return avgOrig; }
            @Override public Number getAverageFeasibility() { return avgFeas; }
            @Override public Number getAverageUsefulness() { return avgUse; }
            @Override public Number getAverageImpact() { return avgImp; }
        });
    }

    @Test
    void authenticatedUserCanSubmitEvaluationWithBackendCalculatedWeightedScore() throws Exception {
        String body = """
                {
                  "originalityScore": 9,
                  "feasibilityScore": 8,
                  "usefulnessScore": 9,
                  "impactScore": 8,
                  "feedback": "Very practical idea. Consider solar power for remote tanks."
                }
                """;

        mockMvc.perform(post("/api/ideas/1/evaluations")
                        .with(user("bob@example.com").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.weightedScore").value(8.55))
                .andExpect(jsonPath("$.hasFeedback").value(true))
                .andExpect(jsonPath("$.evaluatorId").doesNotExist())
                .andExpect(jsonPath("$.email").doesNotExist());
    }

    @Test
    void unauthenticatedAndMissingCsrfSubmissionsAreRejected() throws Exception {
        String body = """
                {"originalityScore":8,"feasibilityScore":8,"usefulnessScore":8,"impactScore":8}
                """;

        mockMvc.perform(post("/api/ideas/1/evaluations")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/ideas/1/evaluations")
                        .with(user("bob@example.com").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidScoresAndOversizedFeedbackAreRejected() throws Exception {
        mockMvc.perform(post("/api/ideas/1/evaluations")
                        .with(user("bob@example.com").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"originalityScore":0,"feasibilityScore":11,"usefulnessScore":null,"impactScore":8}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.originalityScore").exists())
                .andExpect(jsonPath("$.errors.feasibilityScore").exists())
                .andExpect(jsonPath("$.errors.usefulnessScore").exists());

        String longFeedback = "a".repeat(1501);
        mockMvc.perform(post("/api/ideas/1/evaluations")
                        .with(user("bob@example.com").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"originalityScore":8,"feasibilityScore":8,"usefulnessScore":8,"impactScore":8,"feedback":"%s"}
                                """.formatted(longFeedback)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.feedback").exists());
    }

    @Test
    void selfEvaluationAndDuplicateEvaluationAreRejected() throws Exception {
        String body = """
                {"originalityScore":9,"feasibilityScore":9,"usefulnessScore":9,"impactScore":9}
                """;

        // Alice (owner) tries to evaluate her own idea -> 403
        mockMvc.perform(post("/api/ideas/1/evaluations")
                        .with(user("alice@example.com").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("You cannot evaluate your own idea."));

        // Bob evaluates once -> 201
        mockMvc.perform(post("/api/ideas/1/evaluations")
                        .with(user("bob@example.com").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());

        // Bob evaluates same idea again -> 409
        mockMvc.perform(post("/api/ideas/1/evaluations")
                        .with(user("bob@example.com").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("You have already evaluated this idea."));
    }

    @Test
    void publicSummaryShowsOnlyNumericalAveragesWithoutFeedbackOrIdentities() throws Exception {
        mockMvc.perform(post("/api/ideas/1/evaluations")
                        .with(user("bob@example.com").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "originalityScore": 9,
                                  "feasibilityScore": 8,
                                  "usefulnessScore": 9,
                                  "impactScore": 8,
                                  "feedback": "PRIVATE_FEEDBACK_SECRET_TEXT"
                                }
                                """))
                .andExpect(status().isCreated());

        MvcResult result = mockMvc.perform(get("/api/ideas/1/evaluations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ideaId").value(1))
                .andExpect(jsonPath("$.evaluationCount").value(1))
                .andExpect(jsonPath("$.averageWeightedScore").value(8.55))
                .andExpect(jsonPath("$.averageOriginality").value(9.00))
                .andExpect(jsonPath("$.averageFeasibility").value(8.00))
                .andExpect(jsonPath("$.averageUsefulness").value(9.00))
                .andExpect(jsonPath("$.averageImpact").value(8.00))
                .andExpect(jsonPath("$.feedback").doesNotExist())
                .andExpect(jsonPath("$.evaluations").doesNotExist())
                .andReturn();

        String raw = result.getResponse().getContentAsString();
        assertThat(raw).doesNotContain("PRIVATE_FEEDBACK_SECRET_TEXT");
        assertThat(raw).doesNotContain("bob@example.com");
        assertThat(raw).doesNotContain("Bob Reviewer");
        assertThat(raw).doesNotContain("alice@example.com");
        assertThat(raw).doesNotContain("Alice Owner");
    }

    @Test
    void eligibilityEndpointReturnsAccurateStatesAndRequiresAuth() throws Exception {
        // Guest -> 401
        mockMvc.perform(get("/api/ideas/1/evaluations/status"))
                .andExpect(status().isUnauthorized());

        // Owner -> OWN_IDEA
        mockMvc.perform(get("/api/ideas/1/evaluations/status").with(user("alice@example.com").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.canEvaluate").value(false))
                .andExpect(jsonPath("$.reason").value("OWN_IDEA"));

        // Eligible reviewer -> ELIGIBLE
        mockMvc.perform(get("/api/ideas/1/evaluations/status").with(user("bob@example.com").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.canEvaluate").value(true))
                .andExpect(jsonPath("$.reason").value("ELIGIBLE"));

        // After Bob evaluates -> ALREADY_EVALUATED
        mockMvc.perform(post("/api/ideas/1/evaluations")
                        .with(user("bob@example.com").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"originalityScore":8,"feasibilityScore":8,"usefulnessScore":8,"impactScore":8}
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/ideas/1/evaluations/status").with(user("bob@example.com").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.canEvaluate").value(false))
                .andExpect(jsonPath("$.reason").value("ALREADY_EVALUATED"));
    }

    @Test
    void feedbackEndpointIsStrictlyOwnerOnlyAndAnonymous() throws Exception {
        mockMvc.perform(post("/api/ideas/1/evaluations")
                        .with(user("bob@example.com").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "originalityScore": 9,
                                  "feasibilityScore": 8,
                                  "usefulnessScore": 9,
                                  "impactScore": 8,
                                  "feedback": "Add a manual override valve for maintenance."
                                }
                                """))
                .andExpect(status().isCreated());

        // Guest -> 401
        mockMvc.perform(get("/api/ideas/1/evaluations/feedback"))
                .andExpect(status().isUnauthorized());

        // Bob (evaluator, NOT owner) -> 403
        mockMvc.perform(get("/api/ideas/1/evaluations/feedback").with(user("bob@example.com").roles("USER")))
                .andExpect(status().isForbidden());

        // Charlie (another user) -> 403
        mockMvc.perform(get("/api/ideas/1/evaluations/feedback").with(user("charlie@example.com").roles("USER")))
                .andExpect(status().isForbidden());

        // Non-existent idea -> 404
        mockMvc.perform(get("/api/ideas/999/evaluations/feedback").with(user("alice@example.com").roles("USER")))
                .andExpect(status().isNotFound());

        // Alice (owner) -> 200 with anonymous feedback (zero evaluator identity)
        MvcResult ownerResult = mockMvc.perform(get("/api/ideas/1/evaluations/feedback")
                        .with(user("alice@example.com").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].weightedScore").value(8.55))
                .andExpect(jsonPath("$.content[0].feedback").value("Add a manual override valve for maintenance."))
                .andExpect(jsonPath("$.content[0].evaluatorId").doesNotExist())
                .andExpect(jsonPath("$.content[0].evaluatorName").doesNotExist())
                .andExpect(jsonPath("$.content[0].email").doesNotExist())
                .andReturn();

        String body = ownerResult.getResponse().getContentAsString();
        assertThat(body).doesNotContain("bob@example.com");
        assertThat(body).doesNotContain("Bob Reviewer");
        assertThat(body).doesNotContain("8802");
    }
}
