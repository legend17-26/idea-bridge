package com.ideabridge.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class IdeaRatingServiceTest {

    @Mock
    private IdeaRatingRepository ideaRatingRepository;

    @Mock
    private IdeaRepository ideaRepository;

    @Mock
    private UserRepository userRepository;

    private IdeaRatingService ideaRatingService;
    private User owner;
    private User rater;
    private User admin;
    private Idea idea;

    @BeforeEach
    void setUp() {
        ideaRatingService = new IdeaRatingService(ideaRatingRepository, ideaRepository, userRepository);

        owner = new User("Idea Owner", "owner@example.com", "$2a$10$hash", Role.USER);
        owner.setId(10L);

        rater = new User("Community Rater", "rater@example.com", "$2a$10$hash", Role.USER);
        rater.setId(20L);

        admin = new User("Platform Admin", "admin@example.com", "$2a$10$hash", Role.ADMIN);
        admin.setId(30L);

        idea = new Idea(
                owner,
                "Solar Campus Study Pods",
                "Quiet solar-powered study pods for open-air learning.",
                "Students lack shaded power-equipped study seating outdoors.",
                "Install modular solar-roofed pods with USB-C charging.",
                "Environment",
                "Improves student comfort and lowers campus peak energy use."
        );
        idea.setId(100L);
        idea.setModerationStatus(ModerationStatus.VISIBLE);
    }

    @Test
    void submitsNewValidRatingAndRoundsAverageToOneDecimalPlace() {
        when(userRepository.findByEmailIgnoreCase("rater@example.com")).thenReturn(Optional.of(rater));
        when(ideaRepository.findById(100L)).thenReturn(Optional.of(idea));
        when(ideaRatingRepository.findByIdeaIdAndUserId(100L, 20L)).thenReturn(Optional.empty());
        when(ideaRatingRepository.saveAndFlush(any(IdeaRating.class))).thenAnswer(inv -> inv.getArgument(0));

        IdeaRatingRepository.IdeaRatingAggregate agg = mockAggregate(100L, 3L, 4.6666667);
        when(ideaRatingRepository.findAggregateByIdeaId(100L)).thenReturn(Optional.of(agg));

        RatingSubmissionResponse response = ideaRatingService.submitOrUpdateRating(
                100L,
                new CreateOrUpdateRatingRequest(5),
                "rater@example.com"
        );

        assertThat(response.ideaId()).isEqualTo(100L);
        assertThat(response.userRating()).isEqualTo(5);
        assertThat(response.updated()).isFalse();
        assertThat(response.ratingCount()).isEqualTo(3L);
        assertThat(response.averageRating()).isEqualByComparingTo(new BigDecimal("4.7"));
        verify(ideaRatingRepository).saveAndFlush(any(IdeaRating.class));
    }

    @Test
    void updatesExistingRatingWithoutCreatingDuplicate() {
        IdeaRating existing = new IdeaRating(idea, rater, 3);
        existing.setId(500L);

        when(userRepository.findByEmailIgnoreCase("rater@example.com")).thenReturn(Optional.of(rater));
        when(ideaRepository.findById(100L)).thenReturn(Optional.of(idea));
        when(ideaRatingRepository.findByIdeaIdAndUserId(100L, 20L)).thenReturn(Optional.of(existing));
        when(ideaRatingRepository.saveAndFlush(existing)).thenReturn(existing);

        IdeaRatingRepository.IdeaRatingAggregate agg = mockAggregate(100L, 1L, 5.0);
        when(ideaRatingRepository.findAggregateByIdeaId(100L)).thenReturn(Optional.of(agg));

        RatingSubmissionResponse response = ideaRatingService.submitOrUpdateRating(
                100L,
                new CreateOrUpdateRatingRequest(5),
                "rater@example.com"
        );

        assertThat(existing.getRating()).isEqualTo(5);
        assertThat(response.updated()).isTrue();
        assertThat(response.ratingCount()).isEqualTo(1L);
        assertThat(response.averageRating()).isEqualByComparingTo(new BigDecimal("5.0"));
    }

    @Test
    void rejectsOutOfRangeRatings() {
        assertThatThrownBy(() -> ideaRatingService.submitOrUpdateRating(
                100L, new CreateOrUpdateRatingRequest(0), "rater@example.com"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("between 1 and 5");

        assertThatThrownBy(() -> ideaRatingService.submitOrUpdateRating(
                100L, new CreateOrUpdateRatingRequest(6), "rater@example.com"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("between 1 and 5");
    }

    @Test
    void rejectsSelfRating() {
        when(userRepository.findByEmailIgnoreCase("owner@example.com")).thenReturn(Optional.of(owner));
        when(ideaRepository.findById(100L)).thenReturn(Optional.of(idea));

        assertThatThrownBy(() -> ideaRatingService.submitOrUpdateRating(
                100L, new CreateOrUpdateRatingRequest(5), "owner@example.com"))
                .isInstanceOf(SelfRatingException.class)
                .hasMessageContaining("cannot rate your own idea");
    }

    @Test
    void rejectsAdminFromRatingBecauseAdminIsMonitoringOnly() {
        when(userRepository.findByEmailIgnoreCase("admin@example.com")).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> ideaRatingService.submitOrUpdateRating(
                100L, new CreateOrUpdateRatingRequest(4), "admin@example.com"))
                .isInstanceOf(IdeaAccessDeniedException.class)
                .hasMessageContaining("monitoring-only");
    }

    @Test
    void returnsAnonymousSummaryForGuestsAndMonitoringOnlyForAdmin() {
        when(ideaRepository.findById(100L)).thenReturn(Optional.of(idea));
        IdeaRatingRepository.IdeaRatingAggregate agg = mockAggregate(100L, 2L, 3.5);
        when(ideaRatingRepository.findAggregateByIdeaId(100L)).thenReturn(Optional.of(agg));

        IdeaRatingSummaryResponse guestSummary = ideaRatingService.getRatingSummary(100L, null);
        assertThat(guestSummary.averageRating()).isEqualByComparingTo(new BigDecimal("3.5"));
        assertThat(guestSummary.ratingCount()).isEqualTo(2L);
        assertThat(guestSummary.userRating()).isNull();
        assertThat(guestSummary.canRate()).isFalse();
        assertThat(guestSummary.reason()).isEqualTo("UNAUTHENTICATED");

        when(userRepository.findByEmailIgnoreCase("admin@example.com")).thenReturn(Optional.of(admin));
        IdeaRatingSummaryResponse adminSummary = ideaRatingService.getRatingSummary(100L, "admin@example.com");
        assertThat(adminSummary.canRate()).isFalse();
        assertThat(adminSummary.reason()).isEqualTo("ADMIN_MONITORING_ONLY");
    }

    private IdeaRatingRepository.IdeaRatingAggregate mockAggregate(Long ideaId, long count, double avg) {
        IdeaRatingRepository.IdeaRatingAggregate agg = mock(IdeaRatingRepository.IdeaRatingAggregate.class);
        when(agg.getRatingCount()).thenReturn(count);
        when(agg.getAverageRating()).thenReturn(avg);
        return agg;
    }
}
