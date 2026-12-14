package com.ideabridge.repository;

import com.ideabridge.entity.ModerationActionType;
import com.ideabridge.entity.ModerationLog;
import com.ideabridge.entity.ModerationTargetType;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

/**
 * Strictly append-only Spring Data repository for moderation audit records.
 * Extends minimal {@link Repository} rather than JpaRepository so delete,
 * deleteById, deleteAll, and saveAndFlush methods are not exposed at compile time.
 */
public interface ModerationLogRepository extends Repository<ModerationLog, Long> {

    ModerationLog save(ModerationLog moderationLog);

    boolean existsByTargetTypeAndTargetId(ModerationTargetType targetType, Long targetId);

    @Query(
            value = """
                    SELECT m FROM ModerationLog m
                    JOIN FETCH m.admin
                    WHERE (:targetType IS NULL OR m.targetType = :targetType)
                      AND (:actionType IS NULL OR m.actionType = :actionType)
                    ORDER BY m.createdAt DESC, m.id DESC
                    """,
            countQuery = """
                    SELECT COUNT(m.id) FROM ModerationLog m
                    WHERE (:targetType IS NULL OR m.targetType = :targetType)
                      AND (:actionType IS NULL OR m.actionType = :actionType)
                    """
    )
    Page<ModerationLog> searchLogs(
            @Param("targetType") ModerationTargetType targetType,
            @Param("actionType") ModerationActionType actionType,
            Pageable pageable
    );

    @Query(
            value = """
                    SELECT m FROM ModerationLog m
                    JOIN FETCH m.admin
                    WHERE m.targetType = :targetType
                      AND m.targetId = :targetId
                    ORDER BY m.createdAt DESC, m.id DESC
                    """,
            countQuery = """
                    SELECT COUNT(m.id) FROM ModerationLog m
                    WHERE m.targetType = :targetType
                      AND m.targetId = :targetId
                    """
    )
    Page<ModerationLog> findByTarget(
            @Param("targetType") ModerationTargetType targetType,
            @Param("targetId") Long targetId,
            Pageable pageable
    );

    @Query("""
            SELECT m FROM ModerationLog m
            JOIN FETCH m.admin
            ORDER BY m.createdAt DESC, m.id DESC
            """)
    List<ModerationLog> findRecentLogs(Pageable pageable);
}
