package com.ideabridge.repository;

import com.ideabridge.entity.IdeaRating;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface IdeaRatingRepository extends JpaRepository<IdeaRating, Long> {

    Optional<IdeaRating> findByIdeaIdAndUserId(Long ideaId, Long userId);

    boolean existsByIdeaIdAndUserId(Long ideaId, Long userId);

    @Query("""
            SELECT r.idea.id AS ideaId,
                   COUNT(r.id) AS ratingCount,
                   AVG(r.rating) AS averageRating
            FROM IdeaRating r
            WHERE r.idea.id = :ideaId
            GROUP BY r.idea.id
            """)
    Optional<IdeaRatingAggregate> findAggregateByIdeaId(@Param("ideaId") Long ideaId);

    @Query("""
            SELECT r.idea.id AS ideaId,
                   COUNT(r.id) AS ratingCount,
                   AVG(r.rating) AS averageRating
            FROM IdeaRating r
            WHERE r.idea.id IN :ideaIds
            GROUP BY r.idea.id
            """)
    List<IdeaRatingAggregate> findAggregatesByIdeaIds(@Param("ideaIds") List<Long> ideaIds);

    interface IdeaRatingAggregate {
        Long getIdeaId();

        long getRatingCount();

        Double getAverageRating();
    }
}
