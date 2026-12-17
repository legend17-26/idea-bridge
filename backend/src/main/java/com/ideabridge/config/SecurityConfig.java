package com.ideabridge.config;

import com.ideabridge.repository.UserRepository;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.session.HttpSessionEventPublisher;

/**
 * Spring Security configuration for IdeaBridge.
 * Enforces session-based authentication, BCrypt password hashing, cookie-based CSRF protection,
 * real-time account blocking enforcement, and strict ROLE_ADMIN authorization for admin routes.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration authenticationConfiguration
    ) throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    @Bean
    public HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            SecurityContextRepository securityContextRepository,
            SessionRegistry sessionRegistry,
            ObjectProvider<UserRepository> userRepositoryProvider
    ) throws Exception {
        CookieCsrfTokenRepository csrfTokenRepository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        csrfTokenRepository.setCookiePath("/");

        CsrfTokenRequestAttributeHandler csrfRequestHandler = new CsrfTokenRequestAttributeHandler();
        csrfRequestHandler.setCsrfRequestAttributeName(null);

        BlockedUserFilter blockedUserFilter =
                new BlockedUserFilter(userRepositoryProvider.getIfAvailable(), sessionRegistry);

        http
                .cors(Customizer.withDefaults())
                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfTokenRepository)
                        .csrfTokenRequestHandler(csrfRequestHandler)
                )
                .addFilterAfter(new CsrfCookieFilter(), BasicAuthenticationFilter.class)
                .addFilterAfter(blockedUserFilter, AnonymousAuthenticationFilter.class)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .securityContext(securityContext -> securityContext
                        .securityContextRepository(securityContextRepository)
                )
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                        .sessionFixation(fixation -> fixation.changeSessionId())
                )
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, authException) ->
                                writeJsonError(response, HttpServletResponse.SC_UNAUTHORIZED, "Authentication required.")
                        )
                        .accessDeniedHandler((request, response, accessDeniedException) ->
                                writeJsonError(response, HttpServletResponse.SC_FORBIDDEN, "Access denied.")
                        )
                )
                .authorizeHttpRequests(auth -> auth
                        // Strict ROLE_ADMIN protection evaluated BEFORE any static or public matchers
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/admin-dashboard.html", "/js/admin-dashboard.js").hasRole("ADMIN")
                        // User Dashboard page and API require authentication (guests receive 401)
                        .requestMatchers(HttpMethod.GET, "/dashboard.html", "/api/dashboard/me").authenticated()
                        .requestMatchers(
                                HttpMethod.GET,
                                "/",
                                "/index.html",
                                "/login.html",
                                "/register.html",
                                "/explore.html",
                                "/submit-idea.html",
                                "/my-ideas.html",
                                "/css/**",
                                "/js/**",
                                "/api/health"
                        ).permitAll()
                        .requestMatchers(HttpMethod.OPTIONS, "/api/health").permitAll()
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/auth/register",
                                "/api/auth/login",
                                "/api/auth/logout"
                        ).permitAll()
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/auth/me",
                                "/api/ideas/*/evaluations/status"
                        ).authenticated()
                        // User-only participation & submission endpoints (ADMIN is monitoring-only -> 403)
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/ideas/my",
                                "/api/ideas/ratings/my",
                                "/api/ideas/*/evaluations/feedback"
                        ).hasRole("USER")
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/ideas",
                                "/api/ideas/*/evaluations",
                                "/api/ideas/*/ratings"
                        ).hasRole("USER")
                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/ideas/*",
                                "/api/ideas/*/ratings"
                        ).hasRole("USER")
                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/ideas/*"
                        ).hasRole("USER")
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/ideas",
                                "/api/ideas/*",
                                "/api/ideas/*/evaluations",
                                "/api/ideas/*/ratings"
                        ).permitAll()
                        .anyRequest().authenticated()
                );

        return http.build();
    }

    private void writeJsonError(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"message\":\"" + message + "\"}");
    }
}
