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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ideabridge.entity.Idea;
import com.ideabridge.entity.IdeaRating;
import com.ideabridge.entity.ModerationStatus;
import com.ideabridge.entity.Role;
import com.ideabridge.entity.User;
import com.ideabridge.repository.EvaluationRepository;
import com.ideabridge.repository.IdeaRatingRepository;
import com.ideabridge.repository.IdeaRepository;
import com.ideabridge.repository.ModerationLogRepository;
import com.ideabridge.repository.UserRepository;
import java.time.Instant;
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
import org.springframework.dao.InvalidDataAccessResourceUsageException;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class IdeaRatingControllerTest {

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

    @MockitoBean
    private IdeaRatingRepository ideaRatingRepository;

    private final Map<String, User> usersByEmail = new ConcurrentHashMap<>();
    private final Map<Long, Idea> ideasById = new ConcurrentHashMap<>();
    private final Map<String, IdeaRating> ratingsByIdeaAndUser = new ConcurrentHashMap<>();
    private final AtomicLong ratingIdSeq = new AtomicLong(1);

    private User owner;
    private User alice;
    private User bob;
    private User admin;
    private Idea idea;

    @BeforeEach
    void setUp() {
        usersByEmail.clear();
        ideasById.clear();
        ratingsByIdeaAndUser.clear();
        ratingIdSeq.set(1);

        owner = new User("Idea Owner", "owner@example.com", "$2a$10$hash", Role.USER);
        owner.setId(101L);
        alice = new User("Alice Rater", "alice@example.com", "$2a$10$hash", Role.USER);
        alice.setId(102L);
        bob = new User("Bob Rater", "bob@example.com", "$2a$10$hash", Role.USER);
        bob.setId(103L);
        admin = new User("Platform Admin", "admin@example.com", "$2a$10$hash", Role.ADMIN);
        admin.setId(104L);

        for (User u : List.of(owner, alice, bob, admin)) {
            usersByEmail.put(u.getEmail().toLowerCase(Locale.ROOT), u);
        }

        idea = new Idea(
                owner,
                "Community Tool Lending Library",
                "Neighborhood locker system for borrowing household tools.",
                "Residents buy rarely used tools that sit idle.",
                "Provide smart lockers stocked with shared maintenance tools.",
                "Community",
                "Reduces household costs and waste across neighborhoods."
        );
        idea.setId(201L);
        idea.setModerationStatus(ModerationStatus.VISIBLE);
        idea.setCreatedAt(Instant.now());
        idea.setUpdatedAt(Instant.now());
        ideasById.put(idea.getId(), idea);

        when(userRepository.findByEmailIgnoreCase(anyString())).thenAnswer(inv -> {
            String email = inv.getArgument(0);
            return Optional.ofNullable(usersByEmail.get(email.toLowerCase(Locale.ROOT)));
        });
        when(ideaRepository.findById(anyLong())).thenAnswer(inv -> Optional.ofNullable(ideasById.get(inv.getArgument(0))));
        when(evaluationRepository.findAggregateByIdeaId(anyLong())).thenReturn(Optional.empty());

        when(ideaRatingRepository.findByIdeaIdAndUserId(anyLong(), anyLong())).thenAnswer(inv -> {
            Long ideaId = inv.getArgument(0);
            Long userId = inv.getArgument(1);
            return Optional.ofNullable(ratingsByIdeaAndUser.get(ideaId + ":" + userId));
        });

        when(ideaRatingRepository.saveAndFlush(any(IdeaRating.class))).thenAnswer(inv -> {
            IdeaRating r = inv.getArgument(0);
            if (r.getId() == null) {
                r.setId(ratingIdSeq.getAndIncrement());
            }
            ratingsByIdeaAndUser.put(r.getIdea().getId() + ":" + r.getUser().getId(), r);
            return r;
        });

        when(ideaRatingRepository.findAggregateByIdeaId(anyLong())).thenAnswer(inv -> {
            Long ideaId = inv.getArgument(0);
            List<IdeaRating> matching = ratingsByIdeaAndUser.values().stream()
                    .filter(r -> r.getIdea().getId().equals(ideaId))
                    .toList();
            if (matching.isEmpty()) {
                return Optional.empty();
            }
            double avg = matching.stream().mapToInt(IdeaRating::getRating).average().orElse(0.0);
            return Optional.of(new IdeaRatingRepository.IdeaRatingAggregate() {
                @Override
                public Long getIdeaId() {
                    return ideaId;
                }

                @Override
                public long getRatingCount() {
                    return matching.size();
                }

                @Override
                public Double getAverageRating() {
                    return avg;
                }
            });
        });
    }

    @Test
    void unauthenticatedUserCanViewSummaryButCannotSubmitRating() throws Exception {
        mockMvc.perform(get("/api/ideas/201/ratings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ideaId").value(201))
                .andExpect(jsonPath("$.ratingCount").value(0))
                .andExpect(jsonPath("$.averageRating").doesNotExist())
                .andExpect(jsonPath("$.canRate").value(false))
                .andExpect(jsonPath("$.reason").value("UNAUTHENTICATED"));

        mockMvc.perform(post("/api/ideas/201/ratings")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":4}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void authenticatedUsersCanSubmitUpdateAndPreserveAnonymityAndAverages() throws Exception {
        // Alice submits 5 stars -> 201 Created
        MvcResult alicePost = mockMvc.perform(post("/api/ideas/201/ratings")
                        .with(user("alice@example.com").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":5}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userRating").value(5))
                .andExpect(jsonPath("$.averageRating").value(5.0))
                .andExpect(jsonPath("$.ratingCount").value(1))
                .andExpect(jsonPath("$.updated").value(false))
                .andReturn();

        // Anonymity check: no email, fullName, or userId in response
        String postBody = alicePost.getResponse().getContentAsString();
        assertThat(postBody).doesNotContain("alice@example.com", "Alice Rater", "owner@example.com", "userId");

        // Bob submits 4 stars -> average 4.5, count 2
        mockMvc.perform(post("/api/ideas/201/ratings")
                        .with(user("bob@example.com").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":4}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.averageRating").value(4.5))
                .andExpect(jsonPath("$.ratingCount").value(2));

        // Alice updates her rating from 5 to 3 via PUT -> still count 2 (no duplicate!), average 3.5
        mockMvc.perform(put("/api/ideas/201/ratings")
                        .with(user("alice@example.com").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userRating").value(3))
                .andExpect(jsonPath("$.averageRating").value(3.5))
                .andExpect(jsonPath("$.ratingCount").value(2))
                .andExpect(jsonPath("$.updated").value(true));

        // When Alice revisits GET /api/ideas/201/ratings, she sees her own selected rating (3)
        MvcResult summaryRes = mockMvc.perform(get("/api/ideas/201/ratings")
                        .with(user("alice@example.com").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.averageRating").value(3.5))
                .andExpect(jsonPath("$.ratingCount").value(2))
                .andExpect(jsonPath("$.userRating").value(3))
                .andExpect(jsonPath("$.canRate").value(true))
                .andReturn();

        assertThat(summaryRes.getResponse().getContentAsString())
                .doesNotContain("alice@example.com", "bob@example.com", "owner@example.com");

        // Public idea endpoint includes star rating independently of 4-criteria evaluations
        mockMvc.perform(get("/api/ideas/201"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.averageStarRating").value(3.5))
                .andExpect(jsonPath("$.starRatingCount").value(2))
                .andExpect(jsonPath("$.evaluationCount").value(0))
                .andExpect(jsonPath("$.averageWeightedScore").doesNotExist());
    }

    @Test
    void rejectsOutOfRangeRatingsAndSelfRating() throws Exception {
        mockMvc.perform(post("/api/ideas/201/ratings")
                        .with(user("alice@example.com").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":0}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/ideas/201/ratings")
                        .with(user("alice@example.com").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":6}"))
                .andExpect(status().isBadRequest());

        // Self-rating rejected with 403 Forbidden
        mockMvc.perform(post("/api/ideas/201/ratings")
                        .with(user("owner@example.com").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":5}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void enforcesAdminMonitoringOnlyAcrossRatingsIdeasAndEvaluations() throws Exception {
        // Admin cannot submit or update star ratings -> 403
        mockMvc.perform(post("/api/ideas/201/ratings")
                        .with(user("admin@example.com").roles("ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":5}"))
                .andExpect(status().isForbidden());

        // Admin cannot submit ideas -> 403
        mockMvc.perform(post("/api/ideas")
                        .with(user("admin@example.com").roles("ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title":"Admin Test Idea",
                                  "description":"Should be blocked for admin monitoring-only accounts.",
                                  "problemStatement":"Admins must not submit ideas.",
                                  "proposedSolution":"Block at Spring Security and service layer.",
                                  "category":"Technology",
                                  "expectedImpact":"Preserves separation of duties."
                                }
                                """))
                .andExpect(status().isForbidden());

        // Admin cannot access /api/ideas/my -> 403
        mockMvc.perform(get("/api/ideas/my")
                        .with(user("admin@example.com").roles("ADMIN")))
                .andExpect(status().isForbidden());

        // Admin cannot submit 4-criteria evaluations -> 403
        mockMvc.perform(post("/api/ideas/201/evaluations")
                        .with(user("admin@example.com").roles("ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "originalityScore":8,
                                  "feasibilityScore":8,
                                  "usefulnessScore":8,
                                  "impactScore":8,
                                  "feedback":"Admin should not evaluate."
                                }
                                """))
                .andExpect(status().isForbidden());

        // Admin CAN still read public ratings and evaluation status (monitoring-only)
        mockMvc.perform(get("/api/ideas/201/ratings")
                        .with(user("admin@example.com").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.canRate").value(false))
                .andExpect(jsonPath("$.reason").value("ADMIN_MONITORING_ONLY"));

        mockMvc.perform(get("/api/ideas/201/evaluations/status")
                        .with(user("admin@example.com").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.canEvaluate").value(false))
                .andExpect(jsonPath("$.reason").value("ADMIN_MONITORING_ONLY"));
    }

    @Test
    void returns503WithClearMessageWhenV005TableIsMissing() throws Exception {
        when(ideaRatingRepository.findByIdeaIdAndUserId(201L, 102L))
                .thenThrow(new InvalidDataAccessResourceUsageException("Table 'railway.idea_ratings' doesn't exist"));

        mockMvc.perform(post("/api/ideas/201/ratings")
                        .with(user("alice@example.com").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":5}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message")
                        .value("Star ratings are temporarily unavailable until database migration V005 is applied."));
    }

    @Test
    void myRatingsBatchEndpointRespectsRolesAndReturnsOnlyCallerRatings() throws Exception {
        when(ideaRatingRepository.findUserRatingsForIdeas(List.of(201L), 102L))
                .thenReturn(List.of(new IdeaRatingRepository.UserIdeaRatingProjection() {
                    @Override
                    public Long getIdeaId() {
                        return 201L;
                    }

                    @Override
                    public Integer getRating() {
                        return 4;
                    }
                }));

        mockMvc.perform(get("/api/ideas/ratings/my").param("ideaIds", "201")
                        .with(user("alice@example.com").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.201").value(4));

        mockMvc.perform(get("/api/ideas/ratings/my").param("ideaIds", "201"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/ideas/ratings/my").param("ideaIds", "201")
                        .with(user("admin@example.com").roles("ADMIN")))
                .andExpect(status().isForbidden());
    }
}
