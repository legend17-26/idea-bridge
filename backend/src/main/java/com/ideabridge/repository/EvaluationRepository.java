package com.ideabridge.repository;

import com.ideabridge.entity.Evaluation;
import com.ideabridge.entity.ModerationStatus;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EvaluationRepository extends JpaRepository<Evaluation, Long> {

    /**
     * Intentionally unfiltered by moderationStatus so moderating an evaluation
     * never permits the same evaluator to submit a replacement evaluation.
     */
    boolean existsByIdeaIdAndEvaluatorId(Long ideaId, Long evaluatorId);

    /**
     * Intentionally unfiltered by moderationStatus to preserve evaluation history
     * and ON DELETE RESTRICT integrity when an idea owner attempts deletion.
     */
    boolean existsByIdeaId(Long ideaId);

    /**
     * Counts all evaluations submitted by a user (including subsequently hidden ones)
     * so User Dashboard counts do not inadvertently signal moderation decisions.
     */
    long countByEvaluatorId(Long evaluatorId);

    long countByModerationStatus(ModerationStatus moderationStatus);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Evaluation e JOIN FETCH e.idea WHERE e.id = :id")
    Optional<Evaluation> findByIdForUpdate(@Param("id") Long id);

    Page<Evaluation> findByIdeaIdAndModerationStatusOrderByCreatedAtDescIdDesc(
            Long ideaId,
            ModerationStatus moderationStatus,
            Pageable pageable
    );

    @Query("""
            SELECT e.idea.id AS ideaId,
                   COUNT(e.id) AS evaluationCount,
                   AVG(e.weightedScore) AS averageWeightedScore,
                   AVG(e.originalityScore) AS averageOriginality,
                   AVG(e.feasibilityScore) AS averageFeasibility,
                   AVG(e.usefulnessScore) AS averageUsefulness,
                   AVG(e.impactScore) AS averageImpact
            FROM Evaluation e
            WHERE e.idea.id = :ideaId
              AND e.moderationStatus = com.ideabridge.entity.ModerationStatus.VISIBLE
            GROUP BY e.idea.id
            """)
    Optional<IdeaEvaluationAggregate> findAggregateByIdeaId(@Param("ideaId") Long ideaId);

    @Query("""
            SELECT e.idea.id AS ideaId,
                   COUNT(e.id) AS evaluationCount,
                   AVG(e.weightedScore) AS averageWeightedScore,
                   AVG(e.originalityScore) AS averageOriginality,
                   AVG(e.feasibilityScore) AS averageFeasibility,
                   AVG(e.usefulnessScore) AS averageUsefulness,
                   AVG(e.impactScore) AS averageImpact
            FROM Evaluation e
            WHERE e.idea.id IN :ideaIds
              AND e.moderationStatus = com.ideabridge.entity.ModerationStatus.VISIBLE
            GROUP BY e.idea.id
            """)
    List<IdeaEvaluationAggregate> findAggregatesByIdeaIds(@Param("ideaIds") List<Long> ideaIds);

    @Query("""
            SELECT e.evaluator.id AS userId, COUNT(e.id) AS totalCount
            FROM Evaluation e
            WHERE e.evaluator.id IN :userIds
            GROUP BY e.evaluator.id
            """)
    List<IdeaRepository.UserCountProjection> countEvaluationsByEvaluatorIds(@Param("userIds") List<Long> userIds);

    /**
     * Aggregated owner statistics over visible evaluations attached to visible ideas.
     */
    @Query("""
            SELECT COUNT(DISTINCT e.idea.id) AS evaluatedIdeasCount,
                   COUNT(e.id) AS totalEvaluationsReceived,
                   AVG(e.weightedScore) AS averageWeightedScore
            FROM Evaluation e
            WHERE e.idea.user.id = :ownerId
              AND e.moderationStatus = com.ideabridge.entity.ModerationStatus.VISIBLE
              AND e.idea.moderationStatus = com.ideabridge.entity.ModerationStatus.VISIBLE
            """)
    OwnerEvaluationAggregate findOwnerVisibleEvaluationStats(@Param("ownerId") Long ownerId);

    @Query("""
            SELECT e FROM Evaluation e
            JOIN FETCH e.idea
            WHERE e.idea.user.id = :ownerId
              AND e.moderationStatus = com.ideabridge.entity.ModerationStatus.VISIBLE
              AND e.idea.moderationStatus = com.ideabridge.entity.ModerationStatus.VISIBLE
              AND e.feedback IS NOT NULL
              AND TRIM(e.feedback) <> ''
            ORDER BY e.createdAt DESC, e.id DESC
            """)
    List<Evaluation> findRecentVisibleFeedbackForOwner(@Param("ownerId") Long ownerId, Pageable pageable);

    @Query("""
            SELECT e FROM Evaluation e
            JOIN FETCH e.idea
            WHERE e.idea.user.id = :ownerId
              AND e.moderationStatus = com.ideabridge.entity.ModerationStatus.VISIBLE
              AND e.idea.moderationStatus = com.ideabridge.entity.ModerationStatus.VISIBLE
            ORDER BY e.createdAt DESC, e.id DESC
            """)
    List<Evaluation> findRecentVisibleReceivedEvaluationsForOwner(@Param("ownerId") Long ownerId, Pageable pageable);

    @Query("""
            SELECT e FROM Evaluation e
            JOIN FETCH e.idea
            WHERE e.evaluator.id = :evaluatorId
              AND e.idea.moderationStatus = com.ideabridge.entity.ModerationStatus.VISIBLE
            ORDER BY e.createdAt DESC, e.id DESC
            """)
    List<Evaluation> findRecentEvaluationsGivenByUser(@Param("evaluatorId") Long evaluatorId, Pageable pageable);

    /**
     * Platform-wide visible evaluation count and average weighted score across visible ideas.
     */
    @Query("""
            SELECT COUNT(e.id) AS visibleEvaluationCount,
                   AVG(e.weightedScore) AS averageWeightedScore
            FROM Evaluation e
            WHERE e.moderationStatus = com.ideabridge.entity.ModerationStatus.VISIBLE
              AND e.idea.moderationStatus = com.ideabridge.entity.ModerationStatus.VISIBLE
            """)
    PlatformEvaluationAggregate findPlatformVisibleAggregate();

    /**
     * Admin evaluation review query.
     * Intentionally fetches e.idea only and NEVER touches or filters by e.evaluator
     * so evaluator identity remains strictly private.
     */
    @Query(
            value = """
                    SELECT e FROM Evaluation e
                    JOIN FETCH e.idea
                    WHERE (:status IS NULL OR e.moderationStatus = :status)
                      AND (:onlyWithFeedback = false OR (e.feedback IS NOT NULL AND TRIM(e.feedback) <> ''))
                      AND (
                        :keyword IS NULL
                        OR LOWER(e.idea.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                        OR LOWER(COALESCE(e.feedback, '')) LIKE LOWER(CONCAT('%', :keyword, '%'))
                      )
                    ORDER BY e.createdAt DESC, e.id DESC
                    """,
            countQuery = """
                    SELECT COUNT(e.id) FROM Evaluation e
                    WHERE (:status IS NULL OR e.moderationStatus = :status)
                      AND (:onlyWithFeedback = false OR (e.feedback IS NOT NULL AND TRIM(e.feedback) <> ''))
                      AND (
                        :keyword IS NULL
                        OR LOWER(e.idea.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                        OR LOWER(COALESCE(e.feedback, '')) LIKE LOWER(CONCAT('%', :keyword, '%'))
                      )
                    """
    )
    Page<Evaluation> searchEvaluationsForAdmin(
            @Param("keyword") String keyword,
            @Param("status") ModerationStatus status,
            @Param("onlyWithFeedback") boolean onlyWithFeedback,
            Pageable pageable
    );

    interface IdeaEvaluationAggregate {
        Long getIdeaId();

        long getEvaluationCount();

        Number getAverageWeightedScore();

        Number getAverageOriginality();

        Number getAverageFeasibility();

        Number getAverageUsefulness();

        Number getAverageImpact();
    }

    interface OwnerEvaluationAggregate {
        long getEvaluatedIdeasCount();

        long getTotalEvaluationsReceived();

        Number getAverageWeightedScore();
    }

    interface PlatformEvaluationAggregate {
        long getVisibleEvaluationCount();

        Number getAverageWeightedScore();
    }
}
