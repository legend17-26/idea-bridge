package com.ideabridge.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ideabridge.entity.AccountStatus;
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
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UserDashboardControllerTest {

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

    private User alice;
    private User secretEvaluator;
    private Idea visibleIdea;

    @BeforeEach
    void setUp() {
        alice = new User("Alice Innovator", "alice@example.com", "$2a$10$secretHashAlice", Role.USER);
        alice.setId(7701L);
        alice.setCreatedAt(Instant.parse("2026-12-01T10:00:00Z"));

        secretEvaluator = new User("Secret Evaluator", "secret.eval@example.com", "$2a$10$secretHashEval", Role.USER);
        secretEvaluator.setId(7799L);

        visibleIdea = new Idea(
                alice,
                "Smart Campus Water Monitor",
                "Real-time water tank monitoring across campus buildings.",
                "Tanks overflow wasting clean water.",
                "Ultrasonic sensors linked to automated shutoff alerts.",
                "Environment",
                "Saves thousands of liters monthly."
        );
        visibleIdea.setId(501L);
        visibleIdea.setCreatedAt(Instant.parse("2026-12-03T09:00:00Z"));
        visibleIdea.setModerationStatus(ModerationStatus.VISIBLE);

        when(userRepository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.of(alice));
        when(userRepository.findAccountStatusByEmailIgnoreCase("alice@example.com"))
                .thenReturn(Optional.of(AccountStatus.ACTIVE));
    }

    @Test
    void guestReceives401ForUserDashboardPageAndApi() throws Exception {
        mockMvc.perform(get("/api/dashboard/me"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/dashboard.html"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void authenticatedUserReceivesDashboardMetricsAndAnonymousFeedbackWithoutEvaluatorIdentity() throws Exception {
        Evaluation visibleEval = new Evaluation(
                visibleIdea,
                secretEvaluator,
                9, 8, 9, 8,
                new BigDecimal("8.55"),
                "Practical and scalable water conservation concept."
        );
        visibleEval.setId(901L);
        visibleEval.setCreatedAt(Instant.parse("2026-12-05T15:00:00Z"));

        when(ideaRepository.countByUserId(7701L)).thenReturn(2L);
        when(evaluationRepository.findOwnerVisibleEvaluationStats(7701L))
                .thenReturn(new EvaluationRepository.OwnerEvaluationAggregate() {
                    @Override
                    public long getEvaluatedIdeasCount() {
                        return 1L;
                    }

                    @Override
                    public long getTotalEvaluationsReceived() {
                        return 1L;
                    }

                    @Override
                    public Number getAverageWeightedScore() {
                        return new BigDecimal("8.55");
                    }
                });
        // Includes all submitted evaluations (even if one was later moderated)
        when(evaluationRepository.countByEvaluatorId(7701L)).thenReturn(3L);
        when(evaluationRepository.findRecentVisibleFeedbackForOwner(anyLong(), any(Pageable.class)))
                .thenReturn(List.of(visibleEval));
        when(ideaRepository.findTop5ByUserIdOrderByCreatedAtDescIdDesc(7701L))
                .thenReturn(List.of(visibleIdea));
        when(evaluationRepository.findRecentVisibleReceivedEvaluationsForOwner(anyLong(), any(Pageable.class)))
                .thenReturn(List.of(visibleEval));
        when(evaluationRepository.findRecentEvaluationsGivenByUser(anyLong(), any(Pageable.class)))
                .thenReturn(List.of());

        MvcResult result = mockMvc.perform(get("/api/dashboard/me")
                        .with(user("alice@example.com").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profile.fullName").value("Alice Innovator"))
                .andExpect(jsonPath("$.profile.email").value("alice@example.com"))
                .andExpect(jsonPath("$.profile.role").value("USER"))
                .andExpect(jsonPath("$.stats.totalIdeasSubmitted").value(2))
                .andExpect(jsonPath("$.stats.evaluatedIdeasCount").value(1))
                .andExpect(jsonPath("$.stats.totalEvaluationsReceived").value(1))
                .andExpect(jsonPath("$.stats.averageWeightedScore").value(8.55))
                .andExpect(jsonPath("$.stats.evaluationsGiven").value(3))
                .andExpect(jsonPath("$.recentAnonymousFeedback.length()").value(1))
                .andExpect(jsonPath("$.recentAnonymousFeedback[0].ideaTitle").value("Smart Campus Water Monitor"))
                .andExpect(jsonPath("$.recentAnonymousFeedback[0].feedback")
                        .value("Practical and scalable water conservation concept."))
                .andExpect(jsonPath("$.recentActivity.length()").value(2))
                .andReturn();

        String body = result.getResponse().getContentAsString();
        assertThat(body).doesNotContain("Secret Evaluator");
        assertThat(body).doesNotContain("secret.eval@example.com");
        assertThat(body).doesNotContain("7799");
        assertThat(body).doesNotContain("secretHash");
    }

    @Test
    void authenticatedUserCanAccessDashboardHtmlPage() throws Exception {
        mockMvc.perform(get("/dashboard.html")
                        .with(user("alice@example.com").roles("USER")))
                .andExpect(status().isOk());
    }
}
