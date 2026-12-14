package com.ideabridge.controller;

import com.ideabridge.dto.AdminEvaluationResponse;
import com.ideabridge.dto.AdminIdeaResponse;
import com.ideabridge.dto.AdminOverviewResponse;
import com.ideabridge.dto.AdminUserResponse;
import com.ideabridge.dto.ModerationActionRequest;
import com.ideabridge.dto.PagedAdminEvaluationResponse;
import com.ideabridge.dto.PagedAdminIdeaResponse;
import com.ideabridge.dto.PagedAdminUserResponse;
import com.ideabridge.dto.PagedModerationLogResponse;
import com.ideabridge.entity.ModerationTargetType;
import com.ideabridge.service.AdminModerationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Platform administration & moderation endpoints.
 * Protected at the Spring Security layer by .requestMatchers("/api/admin/**").hasRole("ADMIN")
 * and cookie-based CSRF protection on all state-changing POST routes.
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminModerationService adminModerationService;

    public AdminController(AdminModerationService adminModerationService) {
        this.adminModerationService = adminModerationService;
    }

    @GetMapping("/overview")
    public ResponseEntity<AdminOverviewResponse> getOverview() {
        return ResponseEntity.ok(adminModerationService.getOverview());
    }

    @GetMapping("/users")
    public ResponseEntity<PagedAdminUserResponse> getUsers(
            @RequestParam(required = false) String search,
            @RequestParam(required = false, defaultValue = "ALL") String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(adminModerationService.getUsers(search, status, page, size));
    }

    @PostMapping("/users/{userId}/block")
    public ResponseEntity<AdminUserResponse> blockUser(
            @PathVariable Long userId,
            @Valid @RequestBody ModerationActionRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(adminModerationService.blockUser(userId, request, authentication.getName()));
    }

    @PostMapping("/users/{userId}/unblock")
    public ResponseEntity<AdminUserResponse> unblockUser(
            @PathVariable Long userId,
            @Valid @RequestBody ModerationActionRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(adminModerationService.unblockUser(userId, request, authentication.getName()));
    }

    @GetMapping("/users/{userId}/moderation-history")
    public ResponseEntity<PagedModerationLogResponse> getUserModerationHistory(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(adminModerationService.getTargetModerationHistory(
                ModerationTargetType.USER,
                userId,
                page,
                size
        ));
    }

    @GetMapping("/ideas")
    public ResponseEntity<PagedAdminIdeaResponse> getIdeas(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category,
            @RequestParam(required = false, defaultValue = "ALL") String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(adminModerationService.getIdeas(search, category, status, page, size));
    }

    @PostMapping("/ideas/{ideaId}/hide")
    public ResponseEntity<AdminIdeaResponse> hideIdea(
            @PathVariable Long ideaId,
            @Valid @RequestBody ModerationActionRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(adminModerationService.hideIdea(ideaId, request, authentication.getName()));
    }

    @PostMapping("/ideas/{ideaId}/restore")
    public ResponseEntity<AdminIdeaResponse> restoreIdea(
            @PathVariable Long ideaId,
            @Valid @RequestBody ModerationActionRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(adminModerationService.restoreIdea(ideaId, request, authentication.getName()));
    }

    @GetMapping("/ideas/{ideaId}/moderation-history")
    public ResponseEntity<PagedModerationLogResponse> getIdeaModerationHistory(
            @PathVariable Long ideaId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(adminModerationService.getTargetModerationHistory(
                ModerationTargetType.IDEA,
                ideaId,
                page,
                size
        ));
    }

    @GetMapping("/evaluations")
    public ResponseEntity<PagedAdminEvaluationResponse> getEvaluations(
            @RequestParam(required = false) String search,
            @RequestParam(required = false, defaultValue = "ALL") String status,
            @RequestParam(defaultValue = "false") boolean hasFeedback,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(adminModerationService.getEvaluations(search, status, hasFeedback, page, size));
    }

    @PostMapping("/evaluations/{evaluationId}/hide")
    public ResponseEntity<AdminEvaluationResponse> hideEvaluation(
            @PathVariable Long evaluationId,
            @Valid @RequestBody ModerationActionRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                adminModerationService.hideEvaluation(evaluationId, request, authentication.getName())
        );
    }

    @PostMapping("/evaluations/{evaluationId}/restore")
    public ResponseEntity<AdminEvaluationResponse> restoreEvaluation(
            @PathVariable Long evaluationId,
            @Valid @RequestBody ModerationActionRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                adminModerationService.restoreEvaluation(evaluationId, request, authentication.getName())
        );
    }

    @GetMapping("/evaluations/{evaluationId}/moderation-history")
    public ResponseEntity<PagedModerationLogResponse> getEvaluationModerationHistory(
            @PathVariable Long evaluationId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(adminModerationService.getTargetModerationHistory(
                ModerationTargetType.EVALUATION,
                evaluationId,
                page,
                size
        ));
    }

    @GetMapping("/moderation-history")
    public ResponseEntity<PagedModerationLogResponse> getModerationHistory(
            @RequestParam(required = false, defaultValue = "ALL") String targetType,
            @RequestParam(required = false, defaultValue = "ALL") String actionType,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size
    ) {
        return ResponseEntity.ok(
                adminModerationService.getModerationHistory(targetType, actionType, page, size)
        );
    }
}
