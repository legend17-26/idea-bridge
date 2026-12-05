# IdeaBridge Database Setup (MySQL 8.x)

Database configuration guide for **IdeaBridge – A Java-Based Community-Driven Anonymous Idea Sharing and Evaluation Platform**.

- **Database Engine:** MySQL 8.x (`mysql:8.4` in GitHub Codespaces)
- **Database Name:** `ideabridge_db`
- **Application User:** `ideabridge_user`
- **Current Phase:** Phase 1 – Project Setup and MySQL Configuration

> **Phase 1 Scope Notice:** Application tables (`Users`, `Categories`, `Ideas`, `Evaluations`, `Feedback`, `Notifications`) are intentionally **not** created in Phase 1. The complete relational schema, primary keys, foreign keys, and constraints will be finalized before implementing JPA entities and SQL schema scripts in upcoming phases.

---

## Directory Structure

```text
database/
├── init/         # Safe Docker/Codespaces database creation script (no application tables)
├── schema/       # Future SQL schema definitions (table DDL)
├── migrations/   # Future incremental database migration scripts
├── seeds/        # Future non-sensitive development seed data (e.g., default categories)
└── README.md     # MySQL configuration guide
```

---

## 1. GitHub Codespaces Setup (Recommended — Automatic)

When using GitHub Codespaces, MySQL 8.4 is configured automatically by `.devcontainer/docker-compose.yml`:

- Runs as a dedicated Docker Compose service named **`mysql`** on internal port **`3306`** (not exposed publicly).
- Automatically initializes database **`ideabridge_db`** with UTF-8 (`utf8mb4` / `utf8mb4_unicode_ci`) using `database/init/01-init-db.sql`.
- Creates the dedicated application user **`ideabridge_user`**.
- Persists database data across normal restarts using the named Docker volume **`mysql-data`**.
- Uses Docker Compose health checks (`mysqladmin ping`) so the dev container waits until MySQL is healthy.
- Reads `DB_PASSWORD` from your GitHub Codespaces Secret (or an auto-generated per-Codespace password stored in the Git-ignored `.devcontainer/.env` file).

### Verify MySQL Inside Codespaces

```bash
make db-check
```

Or run the MySQL client directly:

```bash
MYSQL_PWD="$DB_PASSWORD" mysql -h "${DB_HOST:-mysql}" -P "${DB_PORT:-3306}" -u "${DB_USERNAME:-ideabridge_user}" -e "SELECT DATABASE() AS active_db, VERSION() AS mysql_version;" "${DB_NAME:-ideabridge_db}"
```

See [`../docs/codespaces-setup.md`](../docs/codespaces-setup.md) for SQLTools GUI setup inside VS Code (no MySQL Workbench required).

---

## 2. How Spring Boot Connects to MySQL

In `backend/src/main/resources/application.properties`, Spring Boot builds the MySQL JDBC URL from environment variables:

```properties
spring.datasource.url=${DB_URL:jdbc:mysql://${DB_HOST:mysql}:${DB_PORT:3306}/${DB_NAME:ideabridge_db}?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8}
spring.datasource.username=${DB_USERNAME:ideabridge_user}
spring.datasource.password=${DB_PASSWORD}
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

spring.jpa.hibernate.ddl-auto=none
spring.jpa.open-in-view=false
```

- **MySQL Connector/J** (`com.mysql:mysql-connector-j`) provides the JDBC driver.
- **HikariCP** validates connectivity to `ideabridge_db` when Spring Boot starts.
- **`spring.jpa.hibernate.ddl-auto=none`** guarantees Hibernate never destroys, alters, or recreates tables automatically in Phase 1.

---

## 3. Optional: Local MySQL 8 Setup (If Not Using Codespaces)

If a team member prefers running MySQL 8.x locally instead of GitHub Codespaces:

1. Install and start **MySQL Community Server 8.x**.
2. Create the database and a dedicated user:
   ```sql
   CREATE DATABASE IF NOT EXISTS ideabridge_db
     CHARACTER SET utf8mb4
     COLLATE utf8mb4_unicode_ci;

   CREATE USER IF NOT EXISTS 'ideabridge_user'@'localhost'
     IDENTIFIED BY 'your_strong_local_password';

   GRANT ALL PRIVILEGES ON ideabridge_db.* TO 'ideabridge_user'@'localhost';
   FLUSH PRIVILEGES;
   ```
3. Export environment variables in your shell before running `mvn spring-boot:run`:
   ```bash
   export DB_HOST=localhost
   export DB_PORT=3306
   export DB_NAME=ideabridge_db
   export DB_USERNAME=ideabridge_user
   export DB_PASSWORD=your_strong_local_password
   ```
4. Never commit real database passwords to GitHub.
