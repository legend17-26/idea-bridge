package com.ideabridge.controller;

import com.ideabridge.dto.CreateOrUpdateRatingRequest;
import com.ideabridge.dto.IdeaRatingSummaryResponse;
import com.ideabridge.dto.RatingSubmissionResponse;
import com.ideabridge.service.IdeaRatingService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Independent anonymous 1-5 star rating endpoints.
 * Strictly separate from /api/ideas/{ideaId}/evaluations.
 */
@RestController
@RequestMapping("/api/ideas")
public class IdeaRatingController {

    private final IdeaRatingService ideaRatingService;

    public IdeaRatingController(IdeaRatingService ideaRatingService) {
        this.ideaRatingService = ideaRatingService;
    }

    @GetMapping("/ratings/my")
    public ResponseEntity<Map<Long, Integer>> getMyRatingsForIdeas(
            @RequestParam(required = false) List<Long> ideaIds,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                ideaRatingService.getUserRatingsForIdeas(ideaIds, authentication.getName())
        );
    }

    @GetMapping("/{ideaId}/ratings")
    public ResponseEntity<IdeaRatingSummaryResponse> getRatingSummary(
            @PathVariable Long ideaId,
            Authentication authentication
    ) {
        String email = (authentication != null && authentication.isAuthenticated()
                && !"anonymousUser".equals(authentication.getName()))
                ? authentication.getName()
                : null;
        return ResponseEntity.ok(ideaRatingService.getRatingSummary(ideaId, email));
    }

    @PostMapping("/{ideaId}/ratings")
    public ResponseEntity<RatingSubmissionResponse> submitRating(
            @PathVariable Long ideaId,
            @Valid @RequestBody CreateOrUpdateRatingRequest request,
            Authentication authentication
    ) {
        RatingSubmissionResponse response = ideaRatingService.submitOrUpdateRating(
                ideaId,
                request,
                authentication.getName()
        );
        HttpStatus status = response.updated() ? HttpStatus.OK : HttpStatus.CREATED;
        return ResponseEntity.status(status).body(response);
    }

    @PutMapping("/{ideaId}/ratings")
    public ResponseEntity<RatingSubmissionResponse> updateRating(
            @PathVariable Long ideaId,
            @Valid @RequestBody CreateOrUpdateRatingRequest request,
            Authentication authentication
    ) {
        RatingSubmissionResponse response = ideaRatingService.submitOrUpdateRating(
                ideaId,
                request,
                authentication.getName()
        );
        return ResponseEntity.ok(response);
    }
}
