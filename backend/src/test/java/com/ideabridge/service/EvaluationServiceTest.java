package com.ideabridge.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ideabridge.dto.CreateEvaluationRequest;
import com.ideabridge.dto.EvaluationSubmissionResponse;
import com.ideabridge.entity.Evaluation;
import com.ideabridge.entity.Idea;
import com.ideabridge.entity.Role;
import com.ideabridge.entity.User;
import com.ideabridge.repository.EvaluationRepository;
import com.ideabridge.repository.IdeaRepository;
import com.ideabridge.repository.UserRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class EvaluationServiceTest {

    private EvaluationRepository evaluationRepository;
    private IdeaRepository ideaRepository;
    private UserRepository userRepository;
    private EvaluationService evaluationService;

    private User owner;
    private User evaluator;
    private Idea idea;

    @BeforeEach
    void setUp() {
        evaluationRepository = mock(EvaluationRepository.class);
        ideaRepository = mock(IdeaRepository.class);
        userRepository = mock(UserRepository.class);
        evaluationService = new EvaluationService(evaluationRepository, ideaRepository, userRepository);

        owner = new User("Owner User", "owner@example.com", "$2a$10$hash1", Role.USER);
        owner.setId(1L);

        evaluator = new User("Evaluator User", "evaluator@example.com", "$2a$10$hash2", Role.USER);
        evaluator.setId(2L);

        idea = new Idea(
                owner,
                "Campus Solar Bench",
                "Description text here",
                "Problem text here",
                "Solution text here",
                "Environment",
                "Impact text here"
        );
        idea.setId(10L);
    }

    @Test
    void calculatesExactWeightedScoresAcrossMultipleCombinations() {
        // Worked example: 9*0.30 + 8*0.25 + 9*0.25 + 8*0.20 = 8.55
        assertThat(evaluationService.calculateWeightedScore(9, 8, 9, 8))
                .isEqualByComparingTo(new BigDecimal("8.55"));

        // Minimum scores: 1.00
        assertThat(evaluationService.calculateWeightedScore(1, 1, 1, 1))
                .isEqualByComparingTo(new BigDecimal("1.00"));

        // Maximum scores: 10.00
        assertThat(evaluationService.calculateWeightedScore(10, 10, 10, 10))
                .isEqualByComparingTo(new BigDecimal("10.00"));

        // Mixed combination: 7*0.30 + 5*0.25 + 6*0.25 + 9*0.20 = 2.10 + 1.25 + 1.50 + 1.80 = 6.65
        assertThat(evaluationService.calculateWeightedScore(7, 5, 6, 9))
                .isEqualByComparingTo(new BigDecimal("6.65"));

        // Half-up rounding of averages
        assertThat(EvaluationService.roundAverage(8.555))
                .isEqualByComparingTo(new BigDecimal("8.56"));
    }

    @Test
    void rejectsOutOfRangeScores() {
        assertThatThrownBy(() -> evaluationService.calculateWeightedScore(0, 5, 5, 5))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> evaluationService.calculateWeightedScore(5, 11, 5, 5))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void preventsSelfEvaluation() {
        when(userRepository.findByEmailIgnoreCase("owner@example.com")).thenReturn(Optional.of(owner));
        when(ideaRepository.findById(10L)).thenReturn(Optional.of(idea));

        CreateEvaluationRequest request = new CreateEvaluationRequest(9, 8, 9, 8, "Great idea");

        assertThatThrownBy(() -> evaluationService.submitEvaluation(10L, request, "owner@example.com"))
                .isInstanceOf(SelfEvaluationException.class)
                .hasMessageContaining("own idea");

        verify(evaluationRepository, never()).saveAndFlush(any(Evaluation.class));
    }

    @Test
    void preventsDuplicateEvaluation() {
        when(userRepository.findByEmailIgnoreCase("evaluator@example.com")).thenReturn(Optional.of(evaluator));
        when(ideaRepository.findById(10L)).thenReturn(Optional.of(idea));
        when(evaluationRepository.existsByIdeaIdAndEvaluatorId(10L, 2L)).thenReturn(true);

        CreateEvaluationRequest request = new CreateEvaluationRequest(8, 8, 8, 8, "Second try");

        assertThatThrownBy(() -> evaluationService.submitEvaluation(10L, request, "evaluator@example.com"))
                .isInstanceOf(DuplicateEvaluationException.class)
                .hasMessageContaining("already evaluated");

        verify(evaluationRepository, never()).saveAndFlush(any(Evaluation.class));
    }

    @Test
    void rejectsNonExistentIdea() {
        when(userRepository.findByEmailIgnoreCase("evaluator@example.com")).thenReturn(Optional.of(evaluator));
        when(ideaRepository.findById(999L)).thenReturn(Optional.empty());

        CreateEvaluationRequest request = new CreateEvaluationRequest(8, 8, 8, 8, null);

        assertThatThrownBy(() -> evaluationService.submitEvaluation(999L, request, "evaluator@example.com"))
                .isInstanceOf(IdeaNotFoundException.class);
    }

    @Test
    void acceptsOptionalBlankFeedbackAsNullAndTrimsNonBlankFeedback() {
        when(userRepository.findByEmailIgnoreCase("evaluator@example.com")).thenReturn(Optional.of(evaluator));
        when(ideaRepository.findById(10L)).thenReturn(Optional.of(idea));
        when(evaluationRepository.existsByIdeaIdAndEvaluatorId(10L, 2L)).thenReturn(false);
        when(evaluationRepository.saveAndFlush(any(Evaluation.class))).thenAnswer(inv -> {
            Evaluation saved = inv.getArgument(0);
            saved.setId(50L);
            saved.setCreatedAt(Instant.now());
            return saved;
        });

        // Blank feedback -> stored as null
        EvaluationSubmissionResponse blankResp = evaluationService.submitEvaluation(
                10L,
                new CreateEvaluationRequest(9, 8, 9, 8, "    "),
                "evaluator@example.com"
        );
        ArgumentCaptor<Evaluation> captor = ArgumentCaptor.forClass(Evaluation.class);
        verify(evaluationRepository).saveAndFlush(captor.capture());
        assertThat(captor.getValue().getFeedback()).isNull();
        assertThat(blankResp.hasFeedback()).isFalse();
        assertThat(blankResp.weightedScore()).isEqualByComparingTo(new BigDecimal("8.55"));

        // Trimmed feedback -> stored cleanly
        EvaluationSubmissionResponse trimmedResp = evaluationService.submitEvaluation(
                10L,
                new CreateEvaluationRequest(9, 8, 9, 8, "  Consider adding battery specs.  "),
                "evaluator@example.com"
        );
        verify(evaluationRepository, org.mockito.Mockito.times(2)).saveAndFlush(captor.capture());
        assertThat(captor.getValue().getFeedback()).isEqualTo("Consider adding battery specs.");
        assertThat(trimmedResp.hasFeedback()).isTrue();
    }
}
