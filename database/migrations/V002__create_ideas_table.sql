-- ==============================================================================
-- Migration: V002__create_ideas_table.sql
-- Phase 5: IdeaBridge Idea Submission and Management
-- Creates the ideas table linked to users(id) with ON DELETE RESTRICT.
-- Hibernate ddl-auto remains 'none'; V001 and existing user records are preserved.
-- ==============================================================================

CREATE TABLE IF NOT EXISTS ideas (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    title VARCHAR(150) NOT NULL,
    description TEXT NOT NULL,
    problem_statement TEXT NOT NULL,
    proposed_solution TEXT NOT NULL,
    category VARCHAR(50) NOT NULL,
    expected_impact TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_ideas_user_id FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT,
    INDEX idx_ideas_category (category),
    INDEX idx_ideas_user_id (user_id),
    INDEX idx_ideas_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
