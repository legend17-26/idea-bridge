package com.ideabridge.service;

import com.ideabridge.dto.CreateOrUpdateRatingRequest;
import com.ideabridge.dto.IdeaRatingSummaryResponse;
import com.ideabridge.dto.RatingSubmissionResponse;
import com.ideabridge.entity.Idea;
import com.ideabridge.entity.IdeaRating;
import com.ideabridge.entity.ModerationStatus;
import com.ideabridge.entity.Role;
import com.ideabridge.entity.User;
import com.ideabridge.repository.IdeaRatingRepository;
import com.ideabridge.repository.IdeaRepository;
import com.ideabridge.repository.UserRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Independent anonymous 1-5 star rating service.
 * Kept strictly separate from EvaluationService and weighted evaluation scores.
 */
@Service
public class IdeaRatingService {

    private static final Logger log = LoggerFactory.getLogger(IdeaRatingService.class);

    private final IdeaRatingRepository ideaRatingRepository;
    private final IdeaRepository ideaRepository;
    private final UserRepository userRepository;

    @Autowired
    public IdeaRatingService(
            ObjectProvider<IdeaRatingRepository> ideaRatingRepositoryProvider,
            IdeaRepository ideaRepository,
            UserRepository userRepository
    ) {
        this(ideaRatingRepositoryProvider.getIfAvailable(), ideaRepository, userRepository);
    }

    public IdeaRatingService(
            IdeaRatingRepository ideaRatingRepository,
            IdeaRepository ideaRepository,
            UserRepository userRepository
    ) {
        this.ideaRatingRepository = ideaRatingRepository;
        this.ideaRepository = ideaRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public IdeaRatingSummaryResponse getRatingSummary(Long ideaId, String authenticatedEmail) {
        Idea idea = findVisibleIdea(ideaId);

        Optional<IdeaRatingRepository.IdeaRatingAggregate> aggregateOpt;
        try {
            aggregateOpt = ideaRatingRepository.findAggregateByIdeaId(ideaId);
        } catch (DataAccessException ex) {
            log.warn("Star rating summary unavailable for ideaId={}; ensure V005__create_idea_ratings_table.sql is applied. Cause: {}", ideaId, ex.getMessage());
            return new IdeaRatingSummaryResponse(ideaId, null, 0L, null, false, "RATINGS_UNAVAILABLE");
        }
        long ratingCount = aggregateOpt.map(IdeaRatingRepository.IdeaRatingAggregate::getRatingCount).orElse(0L);
        BigDecimal averageRating = ratingCount > 0
                ? roundStarAverage(aggregateOpt.get().getAverageRating())
                : null;

        if (authenticatedEmail == null || authenticatedEmail.isBlank()) {
            return new IdeaRatingSummaryResponse(
                    ideaId,
                    averageRating,
                    ratingCount,
                    null,
                    false,
                    "UNAUTHENTICATED"
            );
        }

        User currentUser = findAuthenticatedUser(authenticatedEmail);
        if (currentUser.getRole() == Role.ADMIN) {
            return new IdeaRatingSummaryResponse(
                    ideaId,
                    averageRating,
                    ratingCount,
                    null,
                    false,
                    "ADMIN_MONITORING_ONLY"
            );
        }

        if (idea.getUser() != null && idea.getUser().getId().equals(currentUser.getId())) {
            return new IdeaRatingSummaryResponse(
                    ideaId,
                    averageRating,
                    ratingCount,
                    null,
                    false,
                    "SELF_RATING_NOT_ALLOWED"
            );
        }

        Integer userRating = ideaRatingRepository.findByIdeaIdAndUserId(ideaId, currentUser.getId())
                .map(IdeaRating::getRating)
                .orElse(null);

        return new IdeaRatingSummaryResponse(
                ideaId,
                averageRating,
                ratingCount,
                userRating,
                true,
                userRating != null ? "CAN_UPDATE" : "ELIGIBLE"
        );
    }

    @Transactional
    public RatingSubmissionResponse submitOrUpdateRating(
            Long ideaId,
            CreateOrUpdateRatingRequest request,
            String authenticatedEmail
    ) {
        if (request == null || request.rating() == null) {
            throw new IllegalArgumentException("Star rating is required.");
        }
        int ratingValue = request.rating();
        if (ratingValue < 1 || ratingValue > 5) {
            throw new IllegalArgumentException("Star rating must be between 1 and 5.");
        }

        User rater = findAuthenticatedUser(authenticatedEmail);
        if (rater.getRole() == Role.ADMIN) {
            throw new IdeaAccessDeniedException("Administrator accounts are monitoring-only and cannot rate ideas.");
        }

        Idea idea = findVisibleIdea(ideaId);
        if (idea.getUser() != null && idea.getUser().getId().equals(rater.getId())) {
            throw new SelfRatingException("You cannot rate your own idea.");
        }

        Optional<IdeaRating> existingOpt;
        try {
            existingOpt = ideaRatingRepository.findByIdeaIdAndUserId(ideaId, rater.getId());
        } catch (DataAccessException ex) {
            log.warn("Star ratings table unavailable during lookup for ideaId={}; ensure V005__create_idea_ratings_table.sql is applied. Cause: {}", ideaId, ex.getMessage());
            throw new StarRatingsUnavailableException(
                    "Star ratings are temporarily unavailable until database migration V005 is applied."
            );
        }

        boolean updated;
        if (existingOpt.isPresent()) {
            IdeaRating existing = existingOpt.get();
            existing.setRating(ratingValue);
            try {
                ideaRatingRepository.saveAndFlush(existing);
            } catch (DataIntegrityViolationException ex) {
                throw ex;
            } catch (DataAccessException ex) {
                log.warn("Star ratings table unavailable during update for ideaId={}; ensure V005__create_idea_ratings_table.sql is applied. Cause: {}", ideaId, ex.getMessage());
                throw new StarRatingsUnavailableException(
                        "Star ratings are temporarily unavailable until database migration V005 is applied."
                );
            }
            updated = true;
        } else {
            try {
                IdeaRating created = new IdeaRating(idea, rater, ratingValue);
                ideaRatingRepository.saveAndFlush(created);
                updated = false;
            } catch (DataIntegrityViolationException ex) {
                // Handle concurrent duplicate submission safely by updating the existing row.
                IdeaRating existing = ideaRatingRepository.findByIdeaIdAndUserId(ideaId, rater.getId())
                        .orElseThrow(() -> ex);
                existing.setRating(ratingValue);
                ideaRatingRepository.saveAndFlush(existing);
                updated = true;
            } catch (DataAccessException ex) {
                log.warn("Star ratings table unavailable during insert for ideaId={}; ensure V005__create_idea_ratings_table.sql is applied. Cause: {}", ideaId, ex.getMessage());
                throw new StarRatingsUnavailableException(
                        "Star ratings are temporarily unavailable until database migration V005 is applied."
                );
            }
        }

        Optional<IdeaRatingRepository.IdeaRatingAggregate> aggregateOpt =
                ideaRatingRepository.findAggregateByIdeaId(ideaId);
        long ratingCount = aggregateOpt.map(IdeaRatingRepository.IdeaRatingAggregate::getRatingCount).orElse(1L);
        BigDecimal averageRating = aggregateOpt
                .map(agg -> roundStarAverage(agg.getAverageRating()))
                .orElseGet(() -> BigDecimal.valueOf(ratingValue).setScale(1, RoundingMode.HALF_UP));

        String message = updated
                ? "Your anonymous star rating has been updated."
                : "Thank you! Your anonymous star rating has been recorded.";

        return new RatingSubmissionResponse(
                message,
                ideaId,
                ratingValue,
                averageRating,
                ratingCount,
                updated
        );
    }

    @Transactional(readOnly = true)
    public Map<Long, Integer> getUserRatingsForIdeas(List<Long> ideaIds, String authenticatedEmail) {
        Map<Long, Integer> result = new HashMap<>();
        if (ideaRatingRepository == null || ideaIds == null || ideaIds.isEmpty()
                || authenticatedEmail == null || authenticatedEmail.isBlank()) {
            return result;
        }
        User currentUser = findAuthenticatedUser(authenticatedEmail);
        if (currentUser.getRole() == Role.ADMIN) {
            return result;
        }
        try {
            List<IdeaRatingRepository.UserIdeaRatingProjection> entries =
                    ideaRatingRepository.findUserRatingsForIdeas(ideaIds, currentUser.getId());
            if (entries != null) {
                for (IdeaRatingRepository.UserIdeaRatingProjection entry : entries) {
                    result.put(entry.getIdeaId(), entry.getRating());
                }
            }
        } catch (DataAccessException ex) {
            log.warn("User star ratings lookup unavailable; ensure V005__create_idea_ratings_table.sql is applied. Cause: {}", ex.getMessage());
        }
        return result;
    }

    private Idea findVisibleIdea(Long ideaId) {
        Idea idea = ideaRepository.findById(ideaId)
                .orElseThrow(() -> new IdeaNotFoundException("Idea not found."));
        if (idea.getModerationStatus() != ModerationStatus.VISIBLE) {
            throw new IdeaNotFoundException("Idea not found.");
        }
        return idea;
    }

    private User findAuthenticatedUser(String email) {
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        return userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new UsernameNotFoundException("Authenticated user not found."));
    }

    public static BigDecimal roundStarAverage(Double raw) {
        if (raw == null || raw.isNaN() || raw.isInfinite()) {
            return null;
        }
        return BigDecimal.valueOf(raw).setScale(1, RoundingMode.HALF_UP);
    }
}
