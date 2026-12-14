package com.ideabridge.repository;

import com.ideabridge.entity.Idea;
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

public interface IdeaRepository extends JpaRepository<Idea, Long> {

    List<Idea> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<Idea> findTop5ByUserIdOrderByCreatedAtDescIdDesc(Long userId);

    long countByUserId(Long userId);

    long countByModerationStatus(ModerationStatus moderationStatus);

    List<Idea> findTop5ByOrderByCreatedAtDescIdDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM Idea i WHERE i.id = :id")
    Optional<Idea> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            SELECT i FROM Idea i
            WHERE i.moderationStatus = com.ideabridge.entity.ModerationStatus.VISIBLE
              AND (:category IS NULL OR i.category = :category)
              AND (
                :keyword IS NULL
                OR LOWER(i.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(i.description) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(i.problemStatement) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(i.proposedSolution) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(i.expectedImpact) LIKE LOWER(CONCAT('%', :keyword, '%'))
              )
            ORDER BY i.createdAt DESC, i.id DESC
            """)
    Page<Idea> searchPublicIdeas(
            @Param("category") String category,
            @Param("keyword") String keyword,
            Pageable pageable
    );

    @Query("""
            SELECT i FROM Idea i
            WHERE (:status IS NULL OR i.moderationStatus = :status)
              AND (:category IS NULL OR i.category = :category)
              AND (
                :keyword IS NULL
                OR LOWER(i.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(i.description) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(i.problemStatement) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(i.proposedSolution) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(i.expectedImpact) LIKE LOWER(CONCAT('%', :keyword, '%'))
              )
            ORDER BY i.createdAt DESC, i.id DESC
            """)
    Page<Idea> searchIdeasForAdmin(
            @Param("category") String category,
            @Param("keyword") String keyword,
            @Param("status") ModerationStatus status,
            Pageable pageable
    );

    @Query("""
            SELECT i.user.id AS userId, COUNT(i.id) AS totalCount
            FROM Idea i
            WHERE i.user.id IN :userIds
            GROUP BY i.user.id
            """)
    List<UserCountProjection> countIdeasByUserIds(@Param("userIds") List<Long> userIds);

    @Query("""
            SELECT i.category AS category,
                   COUNT(i.id) AS totalCount,
                   SUM(CASE WHEN i.moderationStatus = com.ideabridge.entity.ModerationStatus.VISIBLE THEN 1 ELSE 0 END) AS visibleCount
            FROM Idea i
            GROUP BY i.category
            ORDER BY COUNT(i.id) DESC, i.category ASC
            """)
    List<CategoryDistributionProjection> findCategoryDistribution();

    interface UserCountProjection {
        Long getUserId();

        long getTotalCount();
    }

    interface CategoryDistributionProjection {
        String getCategory();

        long getTotalCount();

        long getVisibleCount();
    }
}
