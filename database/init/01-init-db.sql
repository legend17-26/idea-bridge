-- Safe Phase 1 database initialization script for Docker / GitHub Codespaces.
-- Ensures ideabridge_db exists with UTF-8 (utf8mb4) support.
-- Application tables (Users, Categories, Ideas, Evaluations, Feedback, Notifications)
-- are intentionally NOT created in Phase 1.

CREATE DATABASE IF NOT EXISTS ideabridge_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
