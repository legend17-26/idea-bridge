package com.ideabridge.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ideabridge.entity.AccountStatus;
import com.ideabridge.entity.Role;
import com.ideabridge.entity.User;
import com.ideabridge.repository.UserRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class AdminBootstrapServiceTest {

    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private AdminBootstrapService adminBootstrapService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        passwordEncoder = new BCryptPasswordEncoder();
        adminBootstrapService = new AdminBootstrapService(userRepository, passwordEncoder);
    }

    @Test
    void provisionsDedicatedAdminWithBCryptHashWhenNoAdminExists() {
        when(userRepository.findAllByRole(Role.ADMIN)).thenReturn(List.of());
        when(userRepository.findByEmailIgnoreCase("owner.admin@ideabridge.example")).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });

        adminBootstrapService.provisionDedicatedAdmin(
                "  Platform Owner  ",
                "Owner.Admin@IdeaBridge.Example",
                "VerySecureAdminPass99!"
        );

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());

        User saved = captor.getValue();
        assertThat(saved.getFullName()).isEqualTo("Platform Owner");
        assertThat(saved.getEmail()).isEqualTo("owner.admin@ideabridge.example");
        assertThat(saved.getRole()).isEqualTo(Role.ADMIN);
        assertThat(saved.getPasswordHash()).isNotEqualTo("VerySecureAdminPass99!");
        assertThat(saved.getPasswordHash()).startsWith("$2");
        assertThat(passwordEncoder.matches("VerySecureAdminPass99!", saved.getPasswordHash())).isTrue();
    }

    @Test
    void restartDoesNotResetExistingDedicatedAdminPassword() {
        String originalHash = passwordEncoder.encode("OriginalAdminPass123!");
        User existingAdmin = new User("Platform Owner", "owner.admin@ideabridge.example", originalHash, Role.ADMIN);
        existingAdmin.setId(1L);

        when(userRepository.findAllByRole(Role.ADMIN)).thenReturn(List.of(existingAdmin));

        // Simulate restart with a different env password -> must NOT overwrite existing password hash
        adminBootstrapService.provisionDedicatedAdmin(
                "Platform Owner",
                "owner.admin@ideabridge.example",
                "DifferentRestartPass456!"
        );

        verify(userRepository, never()).save(any(User.class));
        assertThat(existingAdmin.getPasswordHash()).isEqualTo(originalHash);
        assertThat(passwordEncoder.matches("OriginalAdminPass123!", existingAdmin.getPasswordHash())).isTrue();
        assertThat(passwordEncoder.matches("DifferentRestartPass456!", existingAdmin.getPasswordHash())).isFalse();
    }

    @Test
    void refusesToCreateSecondAdminWhenDifferentAdminAlreadyExists() {
        User existingAdmin = new User("Existing Admin", "existing.admin@ideabridge.example", "$2a$10$hash", Role.ADMIN);
        existingAdmin.setId(1L);
        when(userRepository.findAllByRole(Role.ADMIN)).thenReturn(List.of(existingAdmin));

        assertThatThrownBy(() -> adminBootstrapService.provisionDedicatedAdmin(
                "Second Admin",
                "second.admin@ideabridge.example",
                "SecretPass123!"
        ))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("different ADMIN account already exists")
                .hasMessageNotContaining("SecretPass123!");

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void failsSafelyWhenMultipleAdminsExist() {
        User admin1 = new User("Admin One", "admin1@ideabridge.example", "$2a$10$h1", Role.ADMIN);
        User admin2 = new User("Admin Two", "admin2@ideabridge.example", "$2a$10$h2", Role.ADMIN);
        when(userRepository.findAllByRole(Role.ADMIN)).thenReturn(List.of(admin1, admin2));

        assertThatThrownBy(() -> adminBootstrapService.provisionDedicatedAdmin(
                "Admin One",
                "admin1@ideabridge.example",
                "SecretPass123!"
        ))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("single-admin policy violated");

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void skipsSafelyWithoutCreatingDefaultAdminWhenAllEnvVarsAreBlank() {
        adminBootstrapService.provisionDedicatedAdmin("", "   ", null);
        verify(userRepository, never()).save(any(User.class));
        verify(userRepository, never()).findAllByRole(any());
    }

    @Test
    void failsSafelyOnPartialOrInvalidEnvVarsWithoutLeakingPassword() {
        assertThatThrownBy(() -> adminBootstrapService.provisionDedicatedAdmin(
                "Admin", "admin@ideabridge.example", ""
        ))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Incomplete dedicated administrator configuration");

        assertThatThrownBy(() -> adminBootstrapService.provisionDedicatedAdmin(
                "Admin", "not-an-email", "VerySecret99!"
        ))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid ADMIN_EMAIL")
                .hasMessageNotContaining("VerySecret99!");

        assertThatThrownBy(() -> adminBootstrapService.provisionDedicatedAdmin(
                "Admin", "admin@ideabridge.example", "short"
        ))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid ADMIN_PASSWORD")
                .hasMessageNotContaining("short");

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void refusesToPromoteActiveUserAccountMatchingAdminEmailWithoutModifyingIt() {
        String originalHash = "$2a$10$activeUserHash";
        User activeUser = new User("Regular User", "active.user@ideabridge.example", originalHash, Role.USER);
        activeUser.setId(4L);
        activeUser.setAccountStatus(AccountStatus.ACTIVE);

        when(userRepository.findAllByRole(Role.ADMIN)).thenReturn(List.of());
        when(userRepository.findByEmailIgnoreCase("active.user@ideabridge.example"))
                .thenReturn(Optional.of(activeUser));

        assertThatThrownBy(() -> adminBootstrapService.provisionDedicatedAdmin(
                "Admin", "active.user@ideabridge.example", "ValidPass123!"
        ))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("refusing automatic role promotion")
                .hasMessageNotContaining("ValidPass123!");

        verify(userRepository, never()).save(any(User.class));
        assertThat(activeUser.getRole()).isEqualTo(Role.USER);
        assertThat(activeUser.getPasswordHash()).isEqualTo(originalHash);
        assertThat(activeUser.getAccountStatus()).isEqualTo(AccountStatus.ACTIVE);
    }

    @Test
    void refusesToPromoteBlockedUserAccountMatchingAdminEmailWithoutModifyingIt() {
        String originalHash = "$2a$10$blockedUserHash";
        User blockedUser = new User("Blocked User", "blocked@ideabridge.example", originalHash, Role.USER);
        blockedUser.setId(5L);
        blockedUser.setAccountStatus(AccountStatus.BLOCKED);

        when(userRepository.findAllByRole(Role.ADMIN)).thenReturn(List.of());
        when(userRepository.findByEmailIgnoreCase("blocked@ideabridge.example")).thenReturn(Optional.of(blockedUser));

        assertThatThrownBy(() -> adminBootstrapService.provisionDedicatedAdmin(
                "Admin", "blocked@ideabridge.example", "ValidPass123!"
        ))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("refusing automatic role promotion")
                .hasMessageNotContaining("ValidPass123!");

        verify(userRepository, never()).save(any(User.class));
        assertThat(blockedUser.getRole()).isEqualTo(Role.USER);
        assertThat(blockedUser.getPasswordHash()).isEqualTo(originalHash);
        assertThat(blockedUser.getAccountStatus()).isEqualTo(AccountStatus.BLOCKED);
    }
}
