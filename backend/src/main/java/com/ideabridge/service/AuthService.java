package com.ideabridge.service;

import com.ideabridge.dto.LoginRequest;
import com.ideabridge.dto.RegisterRequest;
import com.ideabridge.dto.UserResponse;
import com.ideabridge.entity.AccountStatus;
import com.ideabridge.entity.Role;
import com.ideabridge.entity.User;
import com.ideabridge.repository.UserRepository;
import java.util.Locale;
import java.util.Optional;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        String normalizedFullName = request.fullName().trim();
        if (normalizedFullName.length() < 2 || normalizedFullName.length() > 100) {
            throw new IllegalArgumentException("Full name must be between 2 and 100 characters.");
        }
        String normalizedEmail = normalizeEmail(request.email());

        if (!request.password().equals(request.confirmPassword())) {
            throw new PasswordMismatchException("Password and confirm password do not match.");
        }

        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateEmailException("An account with this email address already exists.");
        }

        String passwordHash = passwordEncoder.encode(request.password());
        // Always assign Role.USER on public registration; never allow self-registering as ADMIN.
        User user = new User(normalizedFullName, normalizedEmail, passwordHash, Role.USER);
        User savedUser = userRepository.save(user);

        return UserResponse.from(savedUser);
    }

    public Authentication authenticate(LoginRequest request) {
        String normalizedEmail = normalizeEmail(request.email());

        // Verify password BEFORE revealing blocked status so wrong passwords always receive HTTP 401.
        Optional<User> existingUser = userRepository.findByEmailIgnoreCase(normalizedEmail);
        if (existingUser.isPresent() && existingUser.get().getAccountStatus() == AccountStatus.BLOCKED) {
            if (!passwordEncoder.matches(request.password(), existingUser.get().getPasswordHash())) {
                throw new BadCredentialsException("Invalid email or password.");
            }
            throw new AccountBlockedException("Your account has been restricted by an administrator.");
        }

        UsernamePasswordAuthenticationToken authToken =
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.password());
        return authenticationManager.authenticate(authToken);
    }

    @Transactional(readOnly = true)
    public UserResponse getUserByEmail(String email) {
        String normalizedEmail = normalizeEmail(email);
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new UsernameNotFoundException("Authenticated user account not found."));
        return UserResponse.from(user);
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
