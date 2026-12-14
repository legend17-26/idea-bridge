# IdeaBridge — Final Project Checkpoint

**Project:** IdeaBridge – Java-Based Community-Driven Anonymous Idea Sharing and Evaluation Platform

**Tagline:** Connect Ideas. Discover Potential. Build Innovation.

**Checkpoint:** Phase 7 completed  
**Date:** 11 December 2026  
**Status:** Development Phases 1–7 completed; final QA passed within the agreed verification scope.

---

## 1. Project Overview

IdeaBridge is a community-driven platform where users can anonymously share ideas, explore submissions, evaluate ideas using weighted criteria, and receive anonymous feedback.

Administrators can monitor the platform, moderate inappropriate content, and manage accounts while preserving user privacy and maintaining moderation history.

### Main Objectives

- Allow users to register and securely log in.
- Enable anonymous idea sharing.
- Allow users to evaluate ideas using four weighted criteria.
- Display community evaluation scores.
- Provide anonymous feedback to idea owners.
- Provide user dashboards and administrator dashboards.
- Support reversible moderation of ideas, evaluations, and user accounts.

---

## 2. Final Technology Stack

| Layer                | Technology                      |
| -------------------- | ------------------------------- |
| Programming Language | Java 21                         |
| Backend Framework    | Spring Boot 3.4.5               |
| Build Tool           | Maven Wrapper                   |
| Database             | MySQL 8.4                       |
| Persistence          | Spring Data JPA                 |
| Security             | Spring Security                 |
| Authentication       | Session-based authentication    |
| Password Security    | BCrypt                          |
| Frontend             | HTML5, CSS3, Vanilla JavaScript |
| Application Server   | Embedded Apache Tomcat          |
| Testing              | JUnit and Spring Boot Test      |

### Architecture

The project follows a simple monolithic architecture.

- Frontend pages are served by Spring Boot.
- Backend functionality is exposed through REST APIs.
- Spring Data JPA communicates with MySQL.
- Spring Security protects authenticated and administrator-only endpoints.
- The same application serves the frontend and backend.

**Local application URL:** `http://localhost:8080`

No Node.js, React, Docker, Python, or separate frontend server is required.

---

## 3. Completed Development Phases

### Phase 1 — Project Foundation

- Java 21 and Spring Boot setup.
- Maven Wrapper configuration.
- MySQL database connectivity.
- Initial application structure.
- Health endpoint.

### Phase 2 — Frontend Foundation

- Responsive homepage.
- Navigation system.
- HTML, CSS, and JavaScript integration.
- Static resource security configuration.

### Phase 3 — Frontend and Backend Integration

- Spring Boot serves the frontend.
- Initial idea exploration interface.
- API connectivity and application integration.

### Phase 4 — Authentication

- User registration.
- Login and logout.
- BCrypt password hashing.
- Session-based authentication.
- CSRF protection.
- User roles: USER and ADMIN.
- Secure authentication endpoints.

### Phase 5 — Idea Management

- Submit ideas.
- Explore ideas.
- View individual idea details.
- Search and category filtering.
- My Ideas page.
- Edit and delete owner-controlled ideas.
- Anonymous public idea representation.

### Phase 6 — Anonymous Evaluation and Weighted Scoring

Four evaluation criteria:

| Criterion               | Weight |
| ----------------------- | -----: |
| Originality             |    30% |
| Feasibility             |    25% |
| Usefulness              |    25% |
| Practical/Social Impact |    20% |

Each criterion is scored from 1 to 10.

Weighted score:

`(Originality × 0.30) + (Feasibility × 0.25) + (Usefulness × 0.25) + (Impact × 0.20)`

- Scores are calculated using BigDecimal.
- Results are rounded to two decimal places.
- Users cannot evaluate their own ideas.
- Duplicate evaluations are rejected.
- Public users see numerical evaluation summaries.
- Idea owners can view anonymous written feedback.
- Evaluated ideas cannot be physically deleted.

### Phase 7 — User Dashboard and Administration

**User Dashboard**

- Profile information.
- Account status.
- Total ideas submitted.
- Evaluated ideas.
- Evaluations received.
- Average weighted score.
- Evaluations given.
- Recent anonymous feedback.
- Recent activity.

**Administrator Dashboard**

- Overview statistics.
- User management.
- Idea management.
- Evaluation monitoring.
- Moderation history.

**Moderation capabilities**

- Block and unblock users.
- Hide and restore ideas.
- Hide and restore evaluations.
- Mandatory moderation reasons.
- Append-only moderation history.
- Session invalidation for blocked users.
- Prevention of blocking administrators.
- Preservation of original evaluation records.
- Hidden evaluations excluded from public scoring.
- Restored evaluations retain their original scores and feedback.

---

## 4. Database and Migration History

Database: `ideabridge_db`

| Migration | Purpose                                                   |
| --------- | --------------------------------------------------------- |
| V001      | Users and authentication                                  |
| V002      | Ideas and ownership                                       |
| V003      | Anonymous evaluations and weighted scoring                |
| V004      | Account moderation, content moderation, and audit history |

### Main Database Tables

- `users`
- `ideas`
- `evaluations`
- `moderation_logs`

### Database Safety

- Hibernate `ddl-auto=none`.
- Database changes are managed through versioned SQL migrations.
- Foreign-key restrictions preserve evaluation and idea relationships.
- Moderation uses reversible status changes instead of physical deletion.
- Moderation history is retained.

---

## 5. Important API Endpoints

### Authentication

| Method | Endpoint             |
| ------ | -------------------- |
| POST   | `/api/auth/register` |
| POST   | `/api/auth/login`    |
| POST   | `/api/auth/logout`   |
| GET    | `/api/auth/me`       |

### Ideas

| Method | Endpoint          |
| ------ | ----------------- |
| GET    | `/api/ideas`      |
| GET    | `/api/ideas/{id}` |
| POST   | `/api/ideas`      |
| GET    | `/api/ideas/my`   |
| PUT    | `/api/ideas/{id}` |
| DELETE | `/api/ideas/{id}` |

### Evaluations

| Method | Endpoint                                   |
| ------ | ------------------------------------------ |
| POST   | `/api/ideas/{ideaId}/evaluations`          |
| GET    | `/api/ideas/{ideaId}/evaluations`          |
| GET    | `/api/ideas/{ideaId}/evaluations/status`   |
| GET    | `/api/ideas/{ideaId}/evaluations/feedback` |

### Dashboard

| Method | Endpoint            |
| ------ | ------------------- |
| GET    | `/api/dashboard/me` |

### Administration

| Method | Endpoint                                                   |
| ------ | ---------------------------------------------------------- |
| GET    | `/api/admin/overview`                                      |
| GET    | `/api/admin/users`                                         |
| POST   | `/api/admin/users/{userId}/block`                          |
| POST   | `/api/admin/users/{userId}/unblock`                        |
| GET    | `/api/admin/users/{userId}/moderation-history`             |
| GET    | `/api/admin/ideas`                                         |
| POST   | `/api/admin/ideas/{ideaId}/hide`                           |
| POST   | `/api/admin/ideas/{ideaId}/restore`                        |
| GET    | `/api/admin/ideas/{ideaId}/moderation-history`             |
| GET    | `/api/admin/evaluations`                                   |
| POST   | `/api/admin/evaluations/{evaluationId}/hide`               |
| POST   | `/api/admin/evaluations/{evaluationId}/restore`            |
| GET    | `/api/admin/evaluations/{evaluationId}/moderation-history` |
| GET    | `/api/admin/moderation-history`                            |

---

## 6. Security and Privacy

The project implements:

- BCrypt password hashing.
- Session-based authentication.
- CSRF protection.
- Role-based access control.
- Owner-only idea modification.
- Administrator-only dashboard access.
- Anonymous evaluator identities.
- Anonymous idea submitter identities in public and administrative idea listings.
- Owner-only written evaluation feedback.
- Protection against self-evaluation.
- Prevention of duplicate evaluations.
- Mandatory moderation reasons.
- Append-only moderation history.
- Blocked-account session invalidation.

---

## 7. Testing and Verification Results

### Automated Testing

**Latest reported backend test result:**

- Tests run: 58
- Failures: 0
- Errors: 0
- Skipped: 0
- Build result: BUILD SUCCESS

### Browser Verification

| Area                                     | Result |
| ---------------------------------------- | ------ |
| Guest homepage and navigation            | PASS   |
| Guest idea exploration                   | PASS   |
| Guest access restrictions                | PASS   |
| User Dashboard                           | PASS   |
| Admin Dashboard                          | PASS   |
| Admin Overview                           | PASS   |
| Admin Users tab                          | PASS   |
| Admin Ideas tab                          | PASS   |
| Admin Evaluations tab                    | PASS   |
| Moderation History tab                   | PASS   |
| ROLE_USER access restrictions            | PASS   |
| Anonymous feedback privacy               | PASS   |
| Desktop responsiveness                   | PASS   |
| Mobile responsiveness                    | PASS   |
| Keyboard accessibility checks            | PASS   |
| Browser console and application requests | PASS   |
| Admin Ideas CSS polish                   | PASS   |

### Final CSS Verification

- IDs remain on one line.
- Category and status badges do not break mid-word.
- Long descriptions wrap naturally.
- Mobile table scrolling remains inside its table container.
- No horizontal overflow on the overall mobile page.

### Known Minor Improvement

Chrome requested `/favicon.ico` and received HTTP 404. A proper favicon can be added in a future polish update.

### Testing Limitation

Mutating moderation workflows were not executed in the final browser QA because the browser checks were intentionally read-only. Their backend automated tests passed.

---

## 8. Local Development Instructions

### Prerequisites

- JDK 21
- MySQL Server 8.4
- Windows PowerShell
- Project repository

### Start MySQL

Ensure the Windows MySQL service `MySQL84` is running.

### Start the Application

Open PowerShell inside the `backend` directory:

```powershell
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"

.\mvnw.cmd spring-boot:run
```

### Open the Application

```text
http://localhost:8080
```

### Check Application Health

```text
http://localhost:8080/api/health
```

Expected response:

```json
{
  "status": "UP",
  "application": "IdeaBridge"
}
```

### Run Automated Tests

```powershell
.\mvnw.cmd clean test
```

Do not share database passwords or session secrets in source control.

---

## 9. Project Structure

Actual major project areas:

```text
IdeaBridge/
├── README.md
├── Makefile
├── .env.example
├── .gitignore
├── database/
│   ├── README.md
│   ├── init/
│   ├── migrations/
│   │   ├── V001__create_users_table.sql
│   │   ├── V002__create_ideas_table.sql
│   │   ├── V003__create_evaluations_table.sql
│   │   └── V004__platform_moderation.sql
│   ├── schema/
│   └── seeds/
├── docs/
│   ├── codespaces-setup.md
│   ├── problem-statement.md
│   ├── project-overview.md
│   ├── objectives-and-scope.md
│   ├── technology-stack.md
│   ├── system-architecture.md
│   ├── development-roadmap.md
│   └── phase-7-final-project-checkpoint.md
├── frontend/                         # Legacy Phase 1 scaffold (preserved, unused)
└── backend/
    ├── .mvn/
    ├── mvnw
    ├── mvnw.cmd
    ├── pom.xml
    ├── README.md
    └── src/
        ├── main/
        │   ├── java/
        │   └── resources/
        │       ├── application.properties
        │       ├── application-local.properties
        │       └── static/
        │           ├── css/
        │           ├── js/
        │           └── *.html
        └── test/
```

This is a high-level reference. Confirm the actual directory structure before changing or reorganizing files.

---

## 10. Remaining Improvements

These are optional future enhancements, not unfinished Phase 7 requirements:

1. Add a proper favicon.
2. Improve project documentation with API request/response examples.
3. Add screenshots to the final project report.
4. Prepare a complete demonstration script.
5. Prepare viva questions and answers.
6. Consider additional automated tests for moderation concurrency and recovery scenarios.

---

## 11. Final Project Status

IdeaBridge has completed its seven planned development phases.

The project includes authentication, anonymous idea sharing, weighted community evaluation, dashboards, and administrator moderation.

The latest reported automated tests passed 58/58, and the agreed guest, user, administrator, desktop, and mobile browser QA checks passed.

**Project tagline:** Connect Ideas. Discover Potential. Build Innovation.

**Checkpoint status:** Ready for final documentation, college demonstration, and viva preparation.
