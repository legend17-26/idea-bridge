package com.ideabridge.config;

import com.ideabridge.entity.AccountStatus;
import com.ideabridge.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Optional;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Enforces real-time account blocking and session expiration on every authenticated request.
 * If an authenticated account has been blocked or its session expired by an administrator,
 * the HTTP session is invalidated, SecurityContext is cleared, JSESSIONID is expired,
 * and HTTP 403 Forbidden is returned immediately.
 */
public class BlockedUserFilter extends OncePerRequestFilter {

    private static final String BLOCKED_MESSAGE =
            "Your account has been restricted by an administrator.";

    private final UserRepository userRepository;
    private final SessionRegistry sessionRegistry;

    public BlockedUserFilter(UserRepository userRepository, SessionRegistry sessionRegistry) {
        this.userRepository = userRepository;
        this.sessionRegistry = sessionRegistry;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)) {

            HttpSession existingSession = request.getSession(false);
            boolean sessionExpiredByAdmin = false;
            if (existingSession != null && sessionRegistry != null) {
                SessionInformation info = sessionRegistry.getSessionInformation(existingSession.getId());
                if (info != null && info.isExpired()) {
                    sessionExpiredByAdmin = true;
                }
            }

            boolean accountBlocked = false;
            if (userRepository != null) {
                Optional<AccountStatus> status =
                        userRepository.findAccountStatusByEmailIgnoreCase(authentication.getName());
                if (status.isPresent() && status.get() == AccountStatus.BLOCKED) {
                    accountBlocked = true;
                }
            }

            if (accountBlocked || sessionExpiredByAdmin) {
                if (existingSession != null) {
                    if (sessionRegistry != null) {
                        sessionRegistry.removeSessionInformation(existingSession.getId());
                    }
                    try {
                        existingSession.invalidate();
                    } catch (IllegalStateException ignored) {
                        // Session already invalidated
                    }
                }
                SecurityContextHolder.clearContext();

                Cookie sessionCookie = new Cookie("JSESSIONID", "");
                sessionCookie.setPath("/");
                sessionCookie.setHttpOnly(true);
                sessionCookie.setMaxAge(0);
                sessionCookie.setAttribute("SameSite", "Lax");
                response.addCookie(sessionCookie);

                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                response.setCharacterEncoding("UTF-8");
                response.getWriter().write("{\"message\":\"" + BLOCKED_MESSAGE + "\"}");
                return;
            }
        }

        filterChain.doFilter(request, response);
    }
}
