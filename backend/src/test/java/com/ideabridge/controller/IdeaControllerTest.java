package com.ideabridge.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ideabridge.entity.Idea;
import com.ideabridge.entity.ModerationTargetType;
import com.ideabridge.entity.Role;
import com.ideabridge.entity.User;
import com.ideabridge.repository.EvaluationRepository;
import com.ideabridge.repository.IdeaRatingRepository;
import com.ideabridge.repository.IdeaRepository;
import com.ideabridge.repository.ModerationLogRepository;
import com.ideabridge.repository.UserRepository;
import java.time.Instant;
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
import org.springframework.dao.InvalidDataAccessResourceUsageException;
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
class IdeaControllerTest {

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

    private Map<String, User> usersByEmail;
    private Map<Long, Idea> ideasById;
    private AtomicLong ideaIdSeq;

    private User alice;
    private User bob;

    @BeforeEach
    void setUp() {
        usersByEmail = new ConcurrentHashMap<>();
        ideasById = new ConcurrentHashMap<>();
        ideaIdSeq = new AtomicLong(1);

        alice = new User("Alice Creator", "alice@example.com", "$2a$10$dummyhashalice", Role.USER);
        alice.setId(101L);
        bob = new User("Bob Evaluator", "bob@example.com", "$2a$10$dummyhashbob", Role.USER);
        bob.setId(202L);

        usersByEmail.put(alice.getEmail(), alice);
        usersByEmail.put(bob.getEmail(), bob);

        when(userRepository.findByEmailIgnoreCase(anyString())).thenAnswer(inv -> {
            String email = inv.getArgument(0, String.class).toLowerCase(Locale.ROOT);
            return Optional.ofNullable(usersByEmail.get(email));
        });

        when(ideaRepository.save(any(Idea.class))).thenAnswer(inv -> {
            Idea idea = inv.getArgument(0);
            Instant now = Instant.now();
            if (idea.getId() == null) {
                idea.setId(ideaIdSeq.getAndIncrement());
                idea.setCreatedAt(now);
            }
            idea.setUpdatedAt(now);
            ideasById.put(idea.getId(), idea);
            return idea;
        });

        when(ideaRepository.findById(anyLong())).thenAnswer(inv -> {
            Long id = inv.getArgument(0, Long.class);
            return Optional.ofNullable(ideasById.get(id));
        });

        when(ideaRepository.findByUserIdOrderByCreatedAtDesc(anyLong())).thenAnswer(inv -> {
            Long userId = inv.getArgument(0, Long.class);
            return ideasById.values().stream()
                    .filter(i -> i.getUser() != null && i.getUser().getId().equals(userId))
                    .sorted(Comparator.comparing(Idea::getId).reversed())
                    .toList();
        });

        when(ideaRepository.searchPublicIdeas(any(), any(), any(Pageable.class))).thenAnswer(inv -> {
            String category = inv.getArgument(0);
            String keyword = inv.getArgument(1);
            Pageable pageable = inv.getArgument(2);

            List<Idea> filtered = ideasById.values().stream()
                    .filter(i -> category == null || i.getCategory().equals(category))
                    .filter(i -> {
                        if (keyword == null) {
                            return true;
                        }
                        String kw = keyword.toLowerCase(Locale.ROOT);
                        return i.getTitle().toLowerCase(Locale.ROOT).contains(kw)
                                || i.getDescription().toLowerCase(Locale.ROOT).contains(kw)
                                || i.getProblemStatement().toLowerCase(Locale.ROOT).contains(kw)
                                || i.getProposedSolution().toLowerCase(Locale.ROOT).contains(kw)
                                || i.getExpectedImpact().toLowerCase(Locale.ROOT).contains(kw);
                    })
                    .sorted(Comparator.comparing(Idea::getId).reversed())
                    .toList();

            int start = (int) Math.min(pageable.getOffset(), filtered.size());
            int end = Math.min(start + pageable.getPageSize(), filtered.size());
            return new PageImpl<>(filtered.subList(start, end), pageable, filtered.size());
        });

        doAnswer(inv -> {
            Idea idea = inv.getArgument(0);
            ideasById.remove(idea.getId());
            return null;
        }).when(ideaRepository).delete(any(Idea.class));

        when(evaluationRepository.existsByIdeaId(anyLong())).thenReturn(false);
        when(evaluationRepository.findAggregateByIdeaId(anyLong())).thenReturn(Optional.empty());
        when(evaluationRepository.findAggregatesByIdeaIds(any())).thenReturn(List.of());
    }

    private String validIdeaJson(String title, String category) {
        return """
                {
                  "title": "%s",
                  "description": "A concise and clear summary describing this innovative project idea.",
                  "problemStatement": "Communities face an everyday gap that existing solutions fail to address fairly.",
                  "proposedSolution": "Introduce a practical, low-cost, community-supported mechanism that anyone can adopt.",
                  "category": "%s",
                  "expectedImpact": "Improves daily efficiency and measurable social outcomes across local campuses."
                }
                """.formatted(title, category);
    }

    @Test
    void authenticatedUserCanSubmitIdeaSuccessfully() throws Exception {
        mockMvc.perform(post("/api/ideas")
                        .with(user("alice@example.com").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validIdeaJson("  Solar Campus Charging Bench  ", "Environment")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Solar Campus Charging Bench"))
                .andExpect(jsonPath("$.category").value("Environment"))
                .andExpect(jsonPath("$.userId").doesNotExist())
                .andExpect(jsonPath("$.email").doesNotExist())
                .andExpect(jsonPath("$.fullName").doesNotExist());

        Idea saved = ideasById.get(1L);
        assertThat(saved).isNotNull();
        assertThat(saved.getUser().getId()).isEqualTo(101L);
    }

    @Test
    void emptyTitleSubmissionIsRejected() throws Exception {
        mockMvc.perform(post("/api/ideas")
                        .with(user("alice@example.com").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validIdeaJson("   ", "Technology")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists());
    }

    @Test
    void invalidCategorySubmissionIsRejected() throws Exception {
        mockMvc.perform(post("/api/ideas")
                        .with(user("alice@example.com").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validIdeaJson("Smart Library Desk Tracker", "UnknownCategory")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.category").exists());
    }

    @Test
    void unauthenticatedSubmissionIsRejected() throws Exception {
        mockMvc.perform(post("/api/ideas")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validIdeaJson("Smart Library Desk Tracker", "Education")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Authentication required."));
    }

    @Test
    void publicIdeaDiscoveryReturnsIdeasWithoutExposingOwnerIdentity() throws Exception {
        mockMvc.perform(post("/api/ideas")
                        .with(user("alice@example.com").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validIdeaJson("Offline Study Notes Hub", "Education")))
                .andExpect(status().isCreated());

        // Public list endpoint (unauthenticated)
        MvcResult listResult = mockMvc.perform(get("/api/ideas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Offline Study Notes Hub"))
                .andExpect(jsonPath("$.content[0].category").value("Education"))
                .andExpect(jsonPath("$.content[0].userId").doesNotExist())
                .andExpect(jsonPath("$.content[0].user").doesNotExist())
                .andExpect(jsonPath("$.content[0].email").doesNotExist())
                .andExpect(jsonPath("$.content[0].fullName").doesNotExist())
                .andReturn();

        String listBody = listResult.getResponse().getContentAsString();
        assertThat(listBody).doesNotContain("alice@example.com");
        assertThat(listBody).doesNotContain("Alice Creator");
        assertThat(listBody).doesNotContain("101");

        // Public single-idea endpoint (unauthenticated)
        MvcResult detailResult = mockMvc.perform(get("/api/ideas/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Offline Study Notes Hub"))
                .andExpect(jsonPath("$.userId").doesNotExist())
                .andExpect(jsonPath("$.fullName").doesNotExist())
                .andExpect(jsonPath("$.email").doesNotExist())
                .andReturn();

        String detailBody = detailResult.getResponse().getContentAsString();
        assertThat(detailBody).doesNotContain("alice@example.com");
        assertThat(detailBody).doesNotContain("Alice Creator");
    }

    @Test
    void searchAndCategoryFilteringWorkCorrectly() throws Exception {
        mockMvc.perform(post("/api/ideas")
                        .with(user("alice@example.com").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validIdeaJson("Solar Microgrid for Hostels", "Environment")))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/ideas")
                        .with(user("bob@example.com").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validIdeaJson("Rural Clinic Tele-Triage Card", "Healthcare")))
                .andExpect(status().isCreated());

        // Keyword search
        mockMvc.perform(get("/api/ideas").param("search", "Microgrid"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Solar Microgrid for Hostels"));

        // Category filter
        mockMvc.perform(get("/api/ideas").param("category", "Healthcare"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Rural Clinic Tele-Triage Card"));
    }

    @Test
    void authenticatedUserSeesOnlyTheirOwnIdeasAndUnauthenticatedIsBlocked() throws Exception {
        mockMvc.perform(post("/api/ideas")
                        .with(user("alice@example.com").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validIdeaJson("Alice Campus Bike Share", "Environment")))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/ideas")
                        .with(user("bob@example.com").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validIdeaJson("Bob Local Vendor Ledger", "Business")))
                .andExpect(status().isCreated());

        // Unauthenticated /api/ideas/my must be rejected with 401
        mockMvc.perform(get("/api/ideas/my"))
                .andExpect(status().isUnauthorized());

        // Alice sees only Alice's idea
        mockMvc.perform(get("/api/ideas/my").with(user("alice@example.com").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Alice Campus Bike Share"));
    }

    @Test
    void userCannotEditOrDeleteAnotherUsersIdea() throws Exception {
        mockMvc.perform(post("/api/ideas")
                        .with(user("alice@example.com").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validIdeaJson("Alice Protected Concept", "Technology")))
                .andExpect(status().isCreated());

        // Bob tries to edit Alice's idea -> 403 Forbidden
        mockMvc.perform(put("/api/ideas/1")
                        .with(user("bob@example.com").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validIdeaJson("Tampered Title by Bob", "Technology")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("You do not have permission to modify or delete this idea."));

        assertThat(ideasById.get(1L).getTitle()).isEqualTo("Alice Protected Concept");

        // Bob tries to delete Alice's idea -> 403 Forbidden
        mockMvc.perform(delete("/api/ideas/1")
                        .with(user("bob@example.com").roles("USER"))
                        .with(csrf()))
                .andExpect(status().isForbidden());

        assertThat(ideasById.get(1L)).isNotNull();
    }

    @Test
    void ownerCanEditAndDeleteTheirOwnIdea() throws Exception {
        mockMvc.perform(post("/api/ideas")
                        .with(user("alice@example.com").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validIdeaJson("Original Community Idea", "Social Innovation")))
                .andExpect(status().isCreated());

        // Owner edits idea -> 200 OK
        mockMvc.perform(put("/api/ideas/1")
                        .with(user("alice@example.com").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validIdeaJson("Refined Community Idea", "Education")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Refined Community Idea"))
                .andExpect(jsonPath("$.category").value("Education"));

        // Owner deletes idea -> 200 OK
        mockMvc.perform(delete("/api/ideas/1")
                        .with(user("alice@example.com").roles("USER"))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Idea deleted successfully."));

        // Subsequent lookup -> 404 Not Found
        mockMvc.perform(get("/api/ideas/1"))
                .andExpect(status().isNotFound());
    }

    @Test
    void ownerCannotDeleteIdeaThatAlreadyHasEvaluations() throws Exception {
        mockMvc.perform(post("/api/ideas")
                        .with(user("alice@example.com").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validIdeaJson("Evaluated Community Idea", "Technology")))
                .andExpect(status().isCreated());

        when(evaluationRepository.existsByIdeaId(1L)).thenReturn(true);

        mockMvc.perform(delete("/api/ideas/1")
                        .with(user("alice@example.com").roles("USER"))
                        .with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("This idea cannot be deleted because it already has evaluations."));

        assertThat(ideasById.get(1L)).isNotNull();
    }

    @Test
    void whitespacePaddedShortTitleIsRejected() throws Exception {
        mockMvc.perform(post("/api/ideas")
                        .with(user("alice@example.com").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validIdeaJson("   Hi   ", "Technology")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Idea title must be between 5 and 150 characters."));
    }

    @Test
    void unexpectedServerExceptionReturnsSafePredictableJsonError() throws Exception {
        when(ideaRepository.findById(9999L)).thenThrow(new RuntimeException("Simulated database outage"));

        MvcResult result = mockMvc.perform(get("/api/ideas/9999"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("An unexpected server error occurred. Please try again later."))
                .andReturn();

        assertThat(result.getResponse().getContentAsString()).doesNotContain("Simulated database outage");
    }

    @Test
    void ownerCannotDeleteIdeaThatHasModerationHistory() throws Exception {
        mockMvc.perform(post("/api/ideas")
                        .with(user("alice@example.com").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validIdeaJson("Previously Moderated Idea", "Technology")))
                .andExpect(status().isCreated());

        when(evaluationRepository.existsByIdeaId(1L)).thenReturn(false);
        when(moderationLogRepository.existsByTargetTypeAndTargetId(ModerationTargetType.IDEA, 1L))
                .thenReturn(true);

        mockMvc.perform(delete("/api/ideas/1")
                        .with(user("alice@example.com").roles("USER"))
                        .with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("This idea cannot be deleted because it has moderation history."));

        assertThat(ideasById.get(1L)).isNotNull();
    }

    @Test
    void myIdeasReturnsOwnIdeasOnlyAndEmptyListWhenNoneSubmitted() throws Exception {
        // User with no submitted ideas receives 200 OK and []
        mockMvc.perform(get("/api/ideas/my").with(user("bob@example.com").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        // Alice submits an idea
        mockMvc.perform(post("/api/ideas")
                        .with(user("alice@example.com").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validIdeaJson("Alice Personal Idea", "Technology")))
                .andExpect(status().isCreated());

        // Alice sees her own idea
        mockMvc.perform(get("/api/ideas/my").with(user("alice@example.com").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Alice Personal Idea"));

        // Bob still cannot see Alice's idea
        mockMvc.perform(get("/api/ideas/my").with(user("bob@example.com").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void myIdeasAndExploreSucceedEvenWhenStarRatingsTableIsUnavailable() throws Exception {
        mockMvc.perform(post("/api/ideas")
                        .with(user("alice@example.com").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validIdeaJson("Resilient Idea Title", "Education")))
                .andExpect(status().isCreated());

        when(ideaRatingRepository.findAggregatesByIdeaIds(any()))
                .thenThrow(new InvalidDataAccessResourceUsageException("Table 'railway.idea_ratings' doesn't exist"));
        when(ideaRatingRepository.findAggregateByIdeaId(anyLong()))
                .thenThrow(new InvalidDataAccessResourceUsageException("Table 'railway.idea_ratings' doesn't exist"));

        mockMvc.perform(get("/api/ideas/my").with(user("alice@example.com").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Resilient Idea Title"))
                .andExpect(jsonPath("$[0].starRatingCount").value(0))
                .andExpect(jsonPath("$[0].averageStarRating").doesNotExist());

        mockMvc.perform(get("/api/ideas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("Resilient Idea Title"));
    }

    @Test
    void myIdeasRejectsUnauthenticatedAndAdminUsers() throws Exception {
        mockMvc.perform(get("/api/ideas/my"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/ideas/my").with(user("admin@example.com").roles("ADMIN")))
                .andExpect(status().isForbidden());
    }
}
