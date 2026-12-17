package com.ideabridge.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ideabridge.entity.Role;
import com.ideabridge.entity.User;
import com.ideabridge.repository.EvaluationRepository;
import com.ideabridge.repository.IdeaRepository;
import com.ideabridge.repository.ModerationLogRepository;
import com.ideabridge.repository.UserRepository;
import jakarta.servlet.http.HttpSession;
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
class AuthControllerTest {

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

    private Map<String, User> inMemoryUsers;
    private AtomicLong idSequence;

    @BeforeEach
    void setUp() {
        inMemoryUsers = new ConcurrentHashMap<>();
        idSequence = new AtomicLong(1);

        when(userRepository.existsByEmailIgnoreCase(anyString())).thenAnswer(invocation -> {
            String email = invocation.getArgument(0, String.class).toLowerCase(Locale.ROOT);
            return inMemoryUsers.containsKey(email);
        });

        when(userRepository.findByEmailIgnoreCase(anyString())).thenAnswer(invocation -> {
            String email = invocation.getArgument(0, String.class).toLowerCase(Locale.ROOT);
            return Optional.ofNullable(inMemoryUsers.get(email));
        });

        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            if (user.getId() == null) {
                user.setId(idSequence.getAndIncrement());
            }
            inMemoryUsers.put(user.getEmail().toLowerCase(Locale.ROOT), user);
            return user;
        });
    }

    @Test
    void registerCreatesUserWithHashedPasswordAndSafeResponse() throws Exception {
        String body = """
                {
                  "fullName": "Neha Verma",
                  "email": "neha@example.com",
                  "password": "Password123!",
                  "confirmPassword": "Password123!"
                }
                """;

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.id").value(1))
                .andExpect(jsonPath("$.user.fullName").value("Neha Verma"))
                .andExpect(jsonPath("$.user.email").value("neha@example.com"))
                .andExpect(jsonPath("$.user.role").value("USER"))
                .andExpect(jsonPath("$.user.password").doesNotExist())
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist())
                .andReturn();

        assertThat(result.getResponse().getContentAsString()).doesNotContain("Password123!");

        User stored = inMemoryUsers.get("neha@example.com");
        assertThat(stored).isNotNull();
        assertThat(stored.getPasswordHash()).isNotEqualTo("Password123!");
        assertThat(passwordEncoder.matches("Password123!", stored.getPasswordHash())).isTrue();
    }

    @Test
    void registerRejectsDuplicateEmailWithConflict() throws Exception {
        String body = """
                {
                  "fullName": "Rohan Rao",
                  "email": "rohan@example.com",
                  "password": "Password123!",
                  "confirmPassword": "Password123!"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors.email").exists());
    }

    @Test
    void registerRejectsInvalidDataAndMismatchedPasswords() throws Exception {
        String invalidBody = """
                {
                  "fullName": "",
                  "email": "not-an-email",
                  "password": "short",
                  "confirmPassword": ""
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.fullName").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists())
                .andExpect(jsonPath("$.errors.confirmPassword").exists());

        String mismatchBody = """
                {
                  "fullName": "Kiran Mehta",
                  "email": "kiran@example.com",
                  "password": "Password123!",
                  "confirmPassword": "OtherPassword123!"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mismatchBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.confirmPassword").value("Password and confirm password do not match."));
    }

    @Test
    void loginCurrentUserAndLogoutSessionLifecycleWorksEndToEnd() throws Exception {
        String registerBody = """
                {
                  "fullName": "Ananya Iyer",
                  "email": "ananya@example.com",
                  "password": "SecurePass99!",
                  "confirmPassword": "SecurePass99!"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody))
                .andExpect(status().isCreated());

        String loginBody = """
                {
                  "email": "ananya@example.com",
                  "password": "SecurePass99!"
                }
                """;

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Login successful."))
                .andExpect(jsonPath("$.user.fullName").value("Ananya Iyer"))
                .andExpect(jsonPath("$.user.email").value("ananya@example.com"))
                .andExpect(jsonPath("$.user.role").value("USER"))
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist())
                .andReturn();

        HttpSession session = loginResult.getRequest().getSession(false);
        assertThat(session).isNotNull();
        MockHttpSession mockSession = (MockHttpSession) session;

        // Authenticated /api/auth/me returns safe user info
        mockMvc.perform(get("/api/auth/me").session(mockSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.fullName").value("Ananya Iyer"))
                .andExpect(jsonPath("$.email").value("ananya@example.com"))
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        // Logout invalidates session and clears JSESSIONID cookie
        mockMvc.perform(post("/api/auth/logout")
                        .with(csrf())
                        .session(mockSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Logged out successfully."))
                .andExpect(cookie().maxAge("JSESSIONID", 0));

        assertThat(mockSession.isInvalid()).isTrue();

        // Subsequent /api/auth/me without valid session returns 401
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Authentication required."));
    }

    @Test
    void loginRejectsWrongPasswordAndUnknownEmailWithUniformMessage() throws Exception {
        String registerBody = """
                {
                  "fullName": "Vikram Joshi",
                  "email": "vikram@example.com",
                  "password": "CorrectPassword1!",
                  "confirmPassword": "CorrectPassword1!"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody))
                .andExpect(status().isCreated());

        // Wrong password for existing email
        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"vikram@example.com","password":"WrongPassword1!"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password."));

        // Non-existent email returns the exact same generic message
        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"nobody@example.com","password":"WrongPassword1!"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password."));
    }

    @Test
    void currentUserEndpointRejectsUnauthenticatedRequests() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Authentication required."));
    }

    @Test
    void registerRejectsWhitespacePaddedShortFullName() throws Exception {
        String paddedShortName = """
                {
                  "fullName": "  A  ",
                  "email": "padded@example.com",
                  "password": "Password123!",
                  "confirmPassword": "Password123!"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(paddedShortName))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Full name must be between 2 and 100 characters."));
    }

    @Test
    void publicRegistrationIgnoresInjectedAdminRoleAndAlwaysCreatesUser() throws Exception {
        String escalationAttempt = """
                {
                  "fullName": "Attempted Admin",
                  "email": "escalate@example.com",
                  "password": "Password123!",
                  "confirmPassword": "Password123!",
                  "role": "ADMIN"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(escalationAttempt))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.role").value("USER"));

        assertThat(inMemoryUsers.get("escalate@example.com").getRole()).isEqualTo(Role.USER);
    }

    @Test
    void dedicatedAdminCanLoginAndAccessAdminDashboardWhileNormalUserIsDenied() throws Exception {
        User admin = new User(
                "Dedicated Admin",
                "owner.admin@example.com",
                passwordEncoder.encode("AdminPass123!"),
                Role.ADMIN
        );
        admin.setId(99L);
        inMemoryUsers.put(admin.getEmail(), admin);

        // Admin logs in via standard /api/auth/login with CSRF -> receives role=ADMIN
        MvcResult adminLogin = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"owner.admin@example.com","password":"AdminPass123!"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("ADMIN"))
                .andReturn();

        MockHttpSession adminSession = (MockHttpSession) adminLogin.getRequest().getSession(false);
        assertThat(adminSession).isNotNull();

        // Admin can access admin dashboard HTML and admin API
        mockMvc.perform(get("/admin-dashboard.html").session(adminSession))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/admin/overview").session(adminSession))
                .andExpect(status().isOk());

        // Normal user registers, logs in, and is strictly denied admin dashboard & admin API
        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Regular Member",
                                  "email": "member@example.com",
                                  "password": "MemberPass123!",
                                  "confirmPassword": "MemberPass123!"
                                }
                                """))
                .andExpect(status().isCreated());

        MvcResult userLogin = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"member@example.com","password":"MemberPass123!"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("USER"))
                .andReturn();

        MockHttpSession userSession = (MockHttpSession) userLogin.getRequest().getSession(false);
        assertThat(userSession).isNotNull();

        mockMvc.perform(get("/admin-dashboard.html").session(userSession))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/overview").session(userSession))
                .andExpect(status().isForbidden());
    }

    @Test
    void stateChangingAuthEndpointsRequireCsrfToken() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"test@example.com","password":"Password123!"}
                                """))
                .andExpect(status().isForbidden());
    }
}
