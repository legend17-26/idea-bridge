package com.ideabridge.repository;

import com.ideabridge.entity.IdeaRating;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

public interface IdeaRatingRepository extends JpaRepository<IdeaRating, Long> {

    Optional<IdeaRating> findByIdeaIdAndUserId(Long ideaId, Long userId);

    boolean existsByIdeaIdAndUserId(Long ideaId, Long userId);

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    @Query("""
            SELECT r.idea.id AS ideaId,
                   COUNT(r.id) AS ratingCount,
                   AVG(r.rating) AS averageRating
            FROM IdeaRating r
            WHERE r.idea.id = :ideaId
            GROUP BY r.idea.id
            """)
    Optional<IdeaRatingAggregate> findAggregateByIdeaId(@Param("ideaId") Long ideaId);

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    @Query("""
            SELECT r.idea.id AS ideaId,
                   COUNT(r.id) AS ratingCount,
                   AVG(r.rating) AS averageRating
            FROM IdeaRating r
            WHERE r.idea.id IN :ideaIds
            GROUP BY r.idea.id
            """)
    List<IdeaRatingAggregate> findAggregatesByIdeaIds(@Param("ideaIds") List<Long> ideaIds);

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    @Query("""
            SELECT r.idea.id AS ideaId,
                   r.rating AS rating
            FROM IdeaRating r
            WHERE r.idea.id IN :ideaIds
              AND r.user.id = :userId
            """)
    List<UserIdeaRatingProjection> findUserRatingsForIdeas(
            @Param("ideaIds") List<Long> ideaIds,
            @Param("userId") Long userId
    );

    interface IdeaRatingAggregate {
        Long getIdeaId();

        long getRatingCount();

        Double getAverageRating();
    }

    interface UserIdeaRatingProjection {
        Long getIdeaId();

        Integer getRating();
    }
}
