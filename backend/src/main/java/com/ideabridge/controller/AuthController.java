package com.ideabridge.controller;

import com.ideabridge.dto.AuthResponse;
import com.ideabridge.dto.LoginRequest;
import com.ideabridge.dto.RegisterRequest;
import com.ideabridge.dto.UserResponse;
import com.ideabridge.service.AuthService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final SecurityContextRepository securityContextRepository;
    private final SessionRegistry sessionRegistry;

    public AuthController(
            AuthService authService,
            SecurityContextRepository securityContextRepository,
            ObjectProvider<SessionRegistry> sessionRegistryProvider
    ) {
        this.authService = authService;
        this.securityContextRepository = securityContextRepository;
        this.sessionRegistry = sessionRegistryProvider.getIfAvailable();
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        UserResponse createdUser = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new AuthResponse("Registration successful. You can now log in.", createdUser));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {
        Authentication authentication = authService.authenticate(request);

        // Rotate existing session ID to prevent session fixation attacks
        HttpSession existingSession = httpRequest.getSession(false);
        HttpSession activeSession;
        if (existingSession != null) {
            String oldSessionId = existingSession.getId();
            if (sessionRegistry != null) {
                sessionRegistry.removeSessionInformation(oldSessionId);
            }
            httpRequest.changeSessionId();
            activeSession = httpRequest.getSession(false);
        } else {
            activeSession = httpRequest.getSession(true);
        }

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, httpRequest, httpResponse);

        if (sessionRegistry != null && activeSession != null) {
            sessionRegistry.registerNewSession(activeSession.getId(), authentication.getPrincipal());
        }

        UserResponse user = authService.getUserByEmail(authentication.getName());
        return ResponseEntity.ok(new AuthResponse("Login successful.", user));
    }

    @PostMapping("/logout")
    public ResponseEntity<AuthResponse> logout(
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {
        HttpSession session = httpRequest.getSession(false);
        if (session != null) {
            if (sessionRegistry != null) {
                sessionRegistry.removeSessionInformation(session.getId());
            }
            session.invalidate();
        }
        SecurityContextHolder.clearContext();

        Cookie sessionCookie = new Cookie("JSESSIONID", "");
        sessionCookie.setPath("/");
        sessionCookie.setHttpOnly(true);
        sessionCookie.setMaxAge(0);
        sessionCookie.setAttribute("SameSite", "Lax");
        httpResponse.addCookie(sessionCookie);

        return ResponseEntity.ok(AuthResponse.ofMessage("Logged out successfully."));
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponse> currentUser(Authentication authentication) {
        UserResponse user = authService.getUserByEmail(authentication.getName());
        return ResponseEntity.ok(user);
    }
}
