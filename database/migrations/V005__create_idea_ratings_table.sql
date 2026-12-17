-- ==============================================================================
-- Migration: V005__create_idea_ratings_table.sql
-- Phase 8: Independent Anonymous 1-5 Star Rating System
-- Completely separate from the 4-criteria weighted evaluations table (V003).
-- Enforces one rating per user per idea via UNIQUE (idea_id, user_id),
-- allows updating an existing rating, and validates 1..5 via CHECK constraint.
-- Preserves V001-V004 and all existing records untouched.
-- ==============================================================================

CREATE TABLE IF NOT EXISTS idea_ratings (
    id BIGINT NOT NULL AUTO_INCREMENT,
    idea_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    rating TINYINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_idea_ratings_idea_id
        FOREIGN KEY (idea_id) REFERENCES ideas (id) ON DELETE CASCADE,
    CONSTRAINT fk_idea_ratings_user_id
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT uk_idea_ratings_idea_user
        UNIQUE (idea_id, user_id),
    CONSTRAINT chk_idea_ratings_rating CHECK (rating BETWEEN 1 AND 5),
    INDEX idx_idea_ratings_idea_id (idea_id),
    INDEX idx_idea_ratings_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
