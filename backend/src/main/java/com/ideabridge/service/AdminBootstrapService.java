package com.ideabridge.service;

import com.ideabridge.entity.Role;
import com.ideabridge.entity.User;
import com.ideabridge.repository.UserRepository;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Controlled single-administrator provisioning service.
 * Enforces that at most one ADMIN account exists, hashes the initial password with BCrypt,
 * never resets an existing admin's password on restart, and never logs raw passwords.
 */
@Service
public class AdminBootstrapService {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapService.class);
    private static final Pattern BASIC_EMAIL_PATTERN =
            Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminBootstrapService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void provisionDedicatedAdmin(String rawUsername, String rawEmail, String rawPassword) {
        boolean hasUsername = rawUsername != null && !rawUsername.isBlank();
        boolean hasEmail = rawEmail != null && !rawEmail.isBlank();
        boolean hasPassword = rawPassword != null && !rawPassword.isBlank();

        if (!hasUsername && !hasEmail && !hasPassword) {
            log.warn("Dedicated admin bootstrap skipped: ADMIN_USERNAME, ADMIN_EMAIL, and ADMIN_PASSWORD are not set.");
            return;
        }

        if (!hasUsername || !hasEmail || !hasPassword) {
            throw new IllegalStateException(
                    "Incomplete dedicated administrator configuration: ADMIN_USERNAME, ADMIN_EMAIL, and ADMIN_PASSWORD must all be provided."
            );
        }

        String normalizedUsername = rawUsername.trim();
        String normalizedEmail = rawEmail.trim().toLowerCase(Locale.ROOT);

        if (normalizedUsername.length() < 2 || normalizedUsername.length() > 100) {
            throw new IllegalStateException("Invalid ADMIN_USERNAME: must be between 2 and 100 characters.");
        }
        if (normalizedEmail.length() > 255 || !BASIC_EMAIL_PATTERN.matcher(normalizedEmail).matches()) {
            throw new IllegalStateException("Invalid ADMIN_EMAIL: must be a valid email address.");
        }
        if (rawPassword.length() < 8 || rawPassword.length() > 72) {
            throw new IllegalStateException("Invalid ADMIN_PASSWORD: must be between 8 and 72 characters.");
        }

        List<User> existingAdmins = userRepository.findAllByRole(Role.ADMIN);

        if (existingAdmins.size() > 1) {
            throw new IllegalStateException(
                    "Multiple ADMIN accounts detected (" + existingAdmins.size()
                            + "); single-admin policy violated. Manual database reconciliation is required."
            );
        }

        if (existingAdmins.size() == 1) {
            User existingAdmin = existingAdmins.get(0);
            if (existingAdmin.getEmail().equalsIgnoreCase(normalizedEmail)) {
                // Never reset the administrator password on application restart.
                log.info(
                        "Dedicated administrator account already exists (id={}, email={}); preserving existing credentials.",
                        existingAdmin.getId(),
                        existingAdmin.getEmail()
                );
                return;
            }
            throw new IllegalStateException(
                    "A different ADMIN account already exists; refusing to create a second ADMIN or silently change roles. Manual reconciliation is required."
            );
        }

        Optional<User> existingByEmail = userRepository.findByEmailIgnoreCase(normalizedEmail);
        if (existingByEmail.isPresent()) {
            throw new IllegalStateException(
                    "An existing non-ADMIN account already uses ADMIN_EMAIL; refusing automatic role promotion. Manual reconciliation is required."
            );
        }

        String encodedPassword = passwordEncoder.encode(rawPassword);
        User admin = new User(normalizedUsername, normalizedEmail, encodedPassword, Role.ADMIN);
        User saved = userRepository.save(admin);
        log.info(
                "Dedicated administrator account provisioned (id={}, email={}).",
                saved.getId(),
                saved.getEmail()
        );
    }
}
