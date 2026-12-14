-- ==============================================================================
-- Migration: V003__create_evaluations_table.sql
-- Phase 6: IdeaBridge Anonymous Idea Evaluation and Weighted Scoring
-- Creates the evaluations table with ON DELETE RESTRICT on both foreign keys,
-- unique (idea_id, evaluator_id) constraint, and 1..10 CHECK constraints.
-- Preserves V001, V002, existing users, and existing ideas untouched.
-- ==============================================================================

CREATE TABLE IF NOT EXISTS evaluations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    idea_id BIGINT NOT NULL,
    evaluator_id BIGINT NOT NULL,
    originality_score TINYINT NOT NULL,
    feasibility_score TINYINT NOT NULL,
    usefulness_score TINYINT NOT NULL,
    impact_score TINYINT NOT NULL,
    weighted_score DECIMAL(4, 2) NOT NULL,
    feedback TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_evaluations_idea_id
        FOREIGN KEY (idea_id) REFERENCES ideas (id) ON DELETE RESTRICT,
    CONSTRAINT fk_evaluations_evaluator_id
        FOREIGN KEY (evaluator_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT uk_evaluations_idea_evaluator
        UNIQUE (idea_id, evaluator_id),
    CONSTRAINT chk_evaluations_originality CHECK (originality_score BETWEEN 1 AND 10),
    CONSTRAINT chk_evaluations_feasibility CHECK (feasibility_score BETWEEN 1 AND 10),
    CONSTRAINT chk_evaluations_usefulness CHECK (usefulness_score BETWEEN 1 AND 10),
    CONSTRAINT chk_evaluations_impact CHECK (impact_score BETWEEN 1 AND 10),
    INDEX idx_evaluations_idea_created_at (idea_id, created_at, id),
    INDEX idx_evaluations_evaluator_id (evaluator_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
