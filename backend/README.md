# IdeaBridge Backend

Java 21 + Spring Boot 3.4.5 Maven backend for **IdeaBridge – A Java-Based Community-Driven Anonymous Idea Sharing and Evaluation Platform**.

---

## Technology Stack

- **Java 21** (LTS)
- **Spring Boot 3.4.5**
- **Spring Web** (REST APIs)
- **Spring Data JPA & Hibernate**
- **Spring Security** (Phase 1 dependency setup; full authentication implemented in Phase 2)
- **Spring Boot Validation**
- **MySQL Connector/J** (MySQL 8.x)
- **Lombok**
- **Spring Boot DevTools**
- **Maven 3.9+**

---

## Recommended Environment: GitHub Codespaces

You do **not** need to install JDK 21, Maven, or MySQL locally. Launch a GitHub Codespace for this repository and all tools + MySQL 8.4 are pre-configured automatically (see [`../docs/codespaces-setup.md`](../docs/codespaces-setup.md)).

---

## Environment Variables

Spring Boot reads database settings from real environment variables supplied by GitHub Codespaces / Docker Compose (it does not assume `.env` files are auto-loaded):

- `DB_HOST` – defaults to `mysql` (Docker Compose MySQL service hostname)
- `DB_PORT` – defaults to `3306`
- `DB_NAME` – defaults to `ideabridge_db`
- `DB_USERNAME` – defaults to `ideabridge_user`
- `DB_PASSWORD` – required; supplied via GitHub Codespaces Secret or `.devcontainer` setup
- `FRONTEND_URL` – optional; defaults to `http://localhost:5173` (`https://*.app.github.dev` is also allowed for Codespaces)

*(Optional: you may also provide a full `DB_URL` environment variable to override the composed JDBC URL.)*

---

## Build, Run, and Test Commands

Run all commands from the `backend/` directory:

```bash
cd backend
```

### Compile

```bash
mvn clean compile
```

### Run Backend Tests

```bash
mvn clean test
```

### Start the Spring Boot Application

```bash
mvn spring-boot:run
```

The backend runs on port **`8080`**.

---

## Health-Check Endpoint

Verify that the backend is running:

```bash
curl http://localhost:8080/api/health
```

Expected response (`200 OK`):

```json
{
  "status": "UP",
  "application": "IdeaBridge"
}
```

---

## Phase 1 Notes

- Only `GET /api/health` is publicly accessible; all other routes remain protected by Spring Security until Phase 2.
- Hibernate is configured with `spring.jpa.hibernate.ddl-auto=none` so it never creates, modifies, or drops database tables automatically in Phase 1.
- Database entities, repositories, authentication, and business APIs will begin in Phase 2 upon approval.
