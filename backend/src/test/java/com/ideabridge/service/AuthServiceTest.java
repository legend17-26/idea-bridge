package com.ideabridge.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ideabridge.dto.RegisterRequest;
import com.ideabridge.dto.UserResponse;
import com.ideabridge.entity.Role;
import com.ideabridge.entity.User;
import com.ideabridge.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class AuthServiceTest {

    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        passwordEncoder = new BCryptPasswordEncoder();
        AuthenticationManager authenticationManager = mock(AuthenticationManager.class);
        authService = new AuthService(userRepository, passwordEncoder, authenticationManager);
    }

    @Test
    void registerHashesPasswordWithBCryptAndAssignsDefaultUserRole() {
        RegisterRequest request = new RegisterRequest(
                "  Aarav Patel  ",
                "Aarav@Example.com",
                "StrongPass123",
                "StrongPass123"
        );

        when(userRepository.existsByEmailIgnoreCase("aarav@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(1L);
            return user;
        });

        UserResponse response = authService.register(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());

        User saved = userCaptor.getValue();
        assertThat(saved.getFullName()).isEqualTo("Aarav Patel");
        assertThat(saved.getEmail()).isEqualTo("aarav@example.com");
        assertThat(saved.getRole()).isEqualTo(Role.USER);
        assertThat(saved.getPasswordHash()).isNotEqualTo("StrongPass123");
        assertThat(saved.getPasswordHash()).startsWith("$2");
        assertThat(passwordEncoder.matches("StrongPass123", saved.getPasswordHash())).isTrue();

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.fullName()).isEqualTo("Aarav Patel");
        assertThat(response.email()).isEqualTo("aarav@example.com");
        assertThat(response.role()).isEqualTo("USER");
    }

    @Test
    void registerRejectsDuplicateEmail() {
        RegisterRequest request = new RegisterRequest(
                "Priya Sharma",
                "priya@example.com",
                "StrongPass123",
                "StrongPass123"
        );

        when(userRepository.existsByEmailIgnoreCase("priya@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(DuplicateEmailException.class)
                .hasMessageContaining("already exists");

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void registerRejectsMismatchedPasswords() {
        RegisterRequest request = new RegisterRequest(
                "Priya Sharma",
                "priya@example.com",
                "StrongPass123",
                "DifferentPass456"
        );

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(PasswordMismatchException.class)
                .hasMessageContaining("do not match");

        verify(userRepository, never()).save(any(User.class));
    }
}
