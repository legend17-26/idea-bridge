package com.ideabridge.controller;

import com.ideabridge.dto.CreateEvaluationRequest;
import com.ideabridge.dto.EvaluationEligibilityResponse;
import com.ideabridge.dto.EvaluationSubmissionResponse;
import com.ideabridge.dto.IdeaEvaluationSummaryResponse;
import com.ideabridge.dto.PagedOwnerFeedbackResponse;
import com.ideabridge.service.EvaluationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ideas/{ideaId}/evaluations")
public class EvaluationController {

    private final EvaluationService evaluationService;

    public EvaluationController(EvaluationService evaluationService) {
        this.evaluationService = evaluationService;
    }

    @PostMapping
    public ResponseEntity<EvaluationSubmissionResponse> submitEvaluation(
            @PathVariable Long ideaId,
            @Valid @RequestBody CreateEvaluationRequest request,
            Authentication authentication
    ) {
        EvaluationSubmissionResponse created =
                evaluationService.submitEvaluation(ideaId, request, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public ResponseEntity<IdeaEvaluationSummaryResponse> getPublicSummary(@PathVariable Long ideaId) {
        return ResponseEntity.ok(evaluationService.getPublicSummary(ideaId));
    }

    @GetMapping("/status")
    public ResponseEntity<EvaluationEligibilityResponse> getEligibilityStatus(
            @PathVariable Long ideaId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(evaluationService.getEligibilityStatus(ideaId, authentication.getName()));
    }

    @GetMapping("/feedback")
    public ResponseEntity<PagedOwnerFeedbackResponse> getOwnerFeedback(
            @PathVariable Long ideaId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            Authentication authentication
    ) {
        return ResponseEntity.ok(evaluationService.getOwnerFeedback(ideaId, authentication.getName(), page, size));
    }
}
