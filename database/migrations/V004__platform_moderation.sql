-- ==============================================================================
-- IdeaBridge Migration V004: Platform Moderation, Account Blocking & Audit Logs
--
-- Scope:
--   1. Add reversible account blocking columns to `users` (default: ACTIVE).
--   2. Add reversible soft-moderation columns to `ideas` (default: VISIBLE).
--   3. Add reversible soft-moderation columns to `evaluations` (default: VISIBLE).
--   4. Create append-only `moderation_logs` audit table with strict transition
--      CHECK constraints and ON DELETE RESTRICT foreign keys.
--
-- Retention & Foreign-Key Policy:
--   - All pre-existing users, ideas, evaluations, FKs, and unique constraints
--     (including uk_evaluations_idea_evaluator) are preserved intact.
--   - All moderation actor FKs use ON DELETE RESTRICT / ON UPDATE RESTRICT so
--     audit trails can never be orphaned.
--   - Polymorphic target integrity on `moderation_logs` is enforced both by
--     row-level CHECK constraints (validating target_type / action_type /
--     previous_status / new_status transitions) and by transactional service
--     row-locking against non-deletable user/idea/evaluation targets.
-- ==============================================================================

-- 1. User account blocking columns
ALTER TABLE users
    ADD COLUMN account_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' AFTER role,
    ADD COLUMN blocked_reason VARCHAR(500) NULL AFTER account_status,
    ADD COLUMN blocked_at TIMESTAMP NULL AFTER blocked_reason,
    ADD COLUMN blocked_by BIGINT NULL AFTER blocked_at,
    ADD CONSTRAINT chk_users_account_status
        CHECK (account_status IN ('ACTIVE', 'BLOCKED')),
    ADD CONSTRAINT fk_users_blocked_by
        FOREIGN KEY (blocked_by) REFERENCES users(id)
        ON DELETE RESTRICT
        ON UPDATE RESTRICT;

CREATE INDEX idx_users_account_status ON users (account_status);

-- 2. Idea soft-moderation columns
ALTER TABLE ideas
    ADD COLUMN moderation_status VARCHAR(20) NOT NULL DEFAULT 'VISIBLE' AFTER expected_impact,
    ADD COLUMN moderation_reason VARCHAR(500) NULL AFTER moderation_status,
    ADD COLUMN moderated_at TIMESTAMP NULL AFTER moderation_reason,
    ADD COLUMN moderated_by BIGINT NULL AFTER moderated_at,
    ADD CONSTRAINT chk_ideas_moderation_status
        CHECK (moderation_status IN ('VISIBLE', 'HIDDEN')),
    ADD CONSTRAINT fk_ideas_moderated_by
        FOREIGN KEY (moderated_by) REFERENCES users(id)
        ON DELETE RESTRICT
        ON UPDATE RESTRICT;

CREATE INDEX idx_ideas_status_created ON ideas (moderation_status, created_at DESC, id DESC);
CREATE INDEX idx_ideas_status_category ON ideas (moderation_status, category);

-- 3. Evaluation soft-moderation columns
-- Preserves uk_evaluations_idea_evaluator (idea_id, evaluator_id) and existing FKs.
ALTER TABLE evaluations
    ADD COLUMN moderation_status VARCHAR(20) NOT NULL DEFAULT 'VISIBLE' AFTER feedback,
    ADD COLUMN moderation_reason VARCHAR(500) NULL AFTER moderation_status,
    ADD COLUMN moderated_at TIMESTAMP NULL AFTER moderation_reason,
    ADD COLUMN moderated_by BIGINT NULL AFTER moderated_at,
    ADD CONSTRAINT chk_evaluations_moderation_status
        CHECK (moderation_status IN ('VISIBLE', 'HIDDEN')),
    ADD CONSTRAINT fk_evaluations_moderated_by
        FOREIGN KEY (moderated_by) REFERENCES users(id)
        ON DELETE RESTRICT
        ON UPDATE RESTRICT;

CREATE INDEX idx_evaluations_idea_status_created
    ON evaluations (idea_id, moderation_status, created_at DESC, id DESC);
CREATE INDEX idx_evaluations_status_created
    ON evaluations (moderation_status, created_at DESC, id DESC);

-- 4. Append-only Moderation Audit History
CREATE TABLE IF NOT EXISTS moderation_logs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    admin_id BIGINT NOT NULL,
    action_type VARCHAR(30) NOT NULL,
    target_type VARCHAR(20) NOT NULL,
    target_id BIGINT NOT NULL,
    reason VARCHAR(500) NOT NULL,
    previous_status VARCHAR(20) NOT NULL,
    new_status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT chk_moderation_logs_reason_non_empty
        CHECK (CHAR_LENGTH(TRIM(reason)) >= 5),
    CONSTRAINT chk_moderation_logs_transition CHECK (
        (target_type = 'USER' AND action_type = 'BLOCK_USER' AND previous_status = 'ACTIVE' AND new_status = 'BLOCKED')
        OR (target_type = 'USER' AND action_type = 'UNBLOCK_USER' AND previous_status = 'BLOCKED' AND new_status = 'ACTIVE')
        OR (target_type = 'IDEA' AND action_type = 'HIDE_IDEA' AND previous_status = 'VISIBLE' AND new_status = 'HIDDEN')
        OR (target_type = 'IDEA' AND action_type = 'RESTORE_IDEA' AND previous_status = 'HIDDEN' AND new_status = 'VISIBLE')
        OR (target_type = 'EVALUATION' AND action_type = 'HIDE_EVALUATION' AND previous_status = 'VISIBLE' AND new_status = 'HIDDEN')
        OR (target_type = 'EVALUATION' AND action_type = 'RESTORE_EVALUATION' AND previous_status = 'HIDDEN' AND new_status = 'VISIBLE')
    ),
    CONSTRAINT fk_moderation_logs_admin_id
        FOREIGN KEY (admin_id) REFERENCES users(id)
        ON DELETE RESTRICT
        ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_moderation_logs_created_at
    ON moderation_logs (created_at DESC, id DESC);
CREATE INDEX idx_moderation_logs_target
    ON moderation_logs (target_type, target_id, created_at DESC, id DESC);
CREATE INDEX idx_moderation_logs_admin_id
    ON moderation_logs (admin_id);
