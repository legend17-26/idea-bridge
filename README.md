# IdeaBridge

**Connect Ideas. Discover Potential. Build Innovation.**

> **Official Project Title:** IdeaBridge – A Java-Based Community-Driven Anonymous Idea Sharing and Evaluation Platform

**Project Status:** Release Ready (`v1.0.0`) — Phases 1–7 (core platform & moderation), Phase 8.2 (Modern SaaS UI), Phase 9A (Editorial Homepage), Phase 9B (Unified Glassmorphism UI), and Final Release Polish completed; verified with **58/58** automated backend tests passing and full read-only desktop/tablet/mobile browser QA passed.  
For the complete release summary, UI evolution, and verification record, see **[Final Project Release Status](docs/final-release-status.md)** and **[Phase 7 Final Project Checkpoint](docs/phase-7-final-project-checkpoint.md)**.

---

## 1. Project Overview

**IdeaBridge** is a monolithic, community-driven web application where registered users share innovative ideas, discover community submissions anonymously, evaluate other users' ideas using a four-criterion weighted scoring model, and receive constructive anonymous feedback.

Platform administrators have dedicated governance tools to monitor platform metrics, manage account restrictions, moderate ideas and evaluations reversibly, and inspect an append-only moderation audit history—all while strictly preserving evaluator anonymity.

### Core Objectives

- Provide secure user registration, login, logout, and session management.
- Enable structured idea submission while concealing submitter identities in public and administrative idea listings.
- Enforce unbiased, server-side weighted evaluation across four criteria while preventing self-evaluation and duplicate evaluations.
- Deliver private, owner-only anonymous written feedback alongside public numerical evaluation summaries.
- Provide personal User Dashboards and role-protected Administrator Dashboards with reversible moderation and mandatory audit reasons.

---

## 2. Technology Stack

| Layer | Technology |
| :--- | :--- |
| **Language** | Java 21 (LTS) |
| **Backend Framework** | Spring Boot 3.4.5 |
| **Build Tool** | Maven Wrapper (`backend/mvnw.cmd`, `backend/mvnw`) |
| **Database** | MySQL 8.4 (`ideabridge_db`) |
| **Persistence** | Spring Data JPA & Hibernate (`ddl-auto=none`) |
| **Security** | Spring Security (Session-based auth, BCrypt, Cookie CSRF, RBAC) |
| **Frontend** | HTML5, CSS3, Vanilla JavaScript (Native Fetch API) |
| **Runtime Server** | Embedded Apache Tomcat (Port `8080`) |
| **Testing** | JUnit 5 & Spring Boot Test |

### Architecture

IdeaBridge runs as a single Spring Boot application serving both the static frontend (`backend/src/main/resources/static/`) and REST APIs (`/api/**`) on `http://localhost:8080`. No separate frontend build server or Node.js runtime is required.

```text
Browser (HTML5 / CSS3 / Vanilla JS)
  → Spring Security (Sessions, CSRF, RBAC, BlockedUserFilter)
  → REST Controllers (/api/**)
  → Service Layer (Business Logic & BigDecimal Weighted Scoring)
  → Spring Data JPA Repositories
  → MySQL 8.4 (ideabridge_db)
```

---

## 3. Implemented Features (Phases 1–9)

### Authentication & Access Control
- User registration (`POST /api/auth/register`) with validation, unique email enforcement, BCrypt password hashing, and default `USER` role (public `ADMIN` registration is prohibited).
- Session-based login (`POST /api/auth/login`), logout (`POST /api/auth/logout`), and current-user lookup (`GET /api/auth/me`).
- Cookie-based CSRF protection (`XSRF-TOKEN` / `X-XSRF-TOKEN`), `HttpOnly; SameSite=Lax` session cookies, and session fixation protection.

### Anonymous Idea Submission & Discovery
- Structured 6-field idea submission (`Title`, `Category`, `Description`, `Problem Statement`, `Proposed Solution`, `Expected Impact`).
- Public Explore feed (`explore.html`) with keyword search, category filtering, pagination, and strictly anonymous idea DTOs.
- Owner-controlled `My Ideas` (`my-ideas.html`) with editing and deletion (ideas with evaluations or moderation history cannot be physically deleted).

### Anonymous Evaluation & Weighted Scoring
- Authenticated users evaluate other users' ideas on a 1–10 scale across four criteria:
  - **Originality:** `30%`
  - **Feasibility:** `25%`
  - **Usefulness:** `25%`
  - **Practical/Social Impact:** `20%`
- Weighted score calculated exclusively in Java using `BigDecimal` (`RoundingMode.HALF_UP`, 2 decimal places).
- Enforces self-evaluation prevention (`OWN_IDEA`), one evaluation per user per idea (service + database unique constraint), public numerical score summaries, and private owner-only anonymous written feedback.

### User Dashboard (`dashboard.html`)
- Displays profile summary, account status, total ideas submitted, evaluated ideas, evaluations received, average weighted score, evaluations given, recent anonymous feedback (owner-only), and recent personal activity.

### Administrator Dashboard & Moderation (`admin-dashboard.html`)
- Protected by `ROLE_ADMIN` on both backend APIs (`/api/admin/**`) and admin assets (`/admin-dashboard.html`, `/js/admin-dashboard.js`).
- **Overview:** Platform KPIs, category distribution, recent registrations, recent ideas, and recent moderation activity.
- **User Management:** Search/filter users, block/unblock accounts with mandatory reasons, real-time blocked-account enforcement + post-commit session invalidation, and protection against blocking self or other admins.
- **Idea Moderation:** Search/filter ideas anonymously, reversibly hide/restore ideas (hidden ideas are excluded from public discovery).
- **Evaluation Moderation:** Review evaluations with strict evaluator anonymity (no evaluator ID, name, or email exposed), reversibly hide/restore evaluations (hidden evaluations are excluded from public scores and owner feedback).
- **Moderation History:** Immutable, append-only audit log (`moderation_logs`) recording administrator ID, action type, target type/ID, status transition, mandatory reason, and timestamp, viewable globally and per target.

### User Interface & Editorial Glassmorphism Design (Phases 8.2, 9A & 9B)
- Cohesive warm editorial visual language (`#F7F5F0` ivory, `#1C1917` charcoal, `#2C4A3E` forest-slate accent) using 100% local system UI fonts and local static assets (zero external CDN dependencies).
- Persistent transparent frosted-glass homepage navigation over a local 16:9 editorial hero photograph (`css/hero-collaboration.jpg`), dedicated Evaluation Preview section, wordmark-only `"IdeaBridge"` branding across all 8 pages, compact account icon profile dropdown, minimal SVG monogram favicon (`css/favicon.svg`), restrained glassmorphism cards/panels, and full responsive support (`1366px`, `768px`, `375px`).

---

## 4. Database & Migrations

IdeaBridge uses MySQL 8.4 with Hibernate schema generation disabled (`spring.jpa.hibernate.ddl-auto=none`). Schema changes are managed explicitly through versioned SQL scripts in `database/migrations/`:

| Migration File | Purpose |
| :--- | :--- |
| [V001__create_users_table.sql](database/migrations/V001__create_users_table.sql) | Creates `users` table with unique email, BCrypt password hash, and role |
| [V002__create_ideas_table.sql](database/migrations/V002__create_ideas_table.sql) | Creates `ideas` table linked to `users` (`ON DELETE RESTRICT`) with category and owner indexes |
| [V003__create_evaluations_table.sql](database/migrations/V003__create_evaluations_table.sql) | Creates `evaluations` table with 1–10 score checks, `DECIMAL(4,2)` weighted score, optional feedback, and `(idea_id, evaluator_id)` unique constraint |
| [V004__platform_moderation.sql](database/migrations/V004__platform_moderation.sql) | Adds user `account_status`, idea/evaluation `moderation_status`, and append-only `moderation_logs` audit table |

---

## 5. Local Windows Setup & Startup

### Prerequisites

- **JDK 21** (Eclipse Temurin JDK 21)
- **MySQL Server 8.4** running as the Windows service `MySQL84`
- **Windows PowerShell**

### Database Configuration

`backend/src/main/resources/application.properties` targets `localhost:3306/ideabridge_db` with user `ideabridge_user` by default and imports optional local overrides via:

```properties
spring.config.import=optional:classpath:application-local.properties
```

Supply your local MySQL password either through environment variables (`DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`) or by copying `backend/src/main/resources/application-local.properties.example` to the Git-ignored file `backend/src/main/resources/application-local.properties` and setting your local password. Never commit real credentials to version control.

Ensure the `MySQL84` Windows service is running and that migrations `V001`–`V004` from `database/migrations/` have been applied to `ideabridge_db`.

### Start the Application

From Windows PowerShell inside the `backend` directory:

```powershell
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"

.\mvnw.cmd spring-boot:run
```

### Verify the Running Application

- **Application URL:** `http://localhost:8080`
- **Health Endpoint:** `http://localhost:8080/api/health`

Expected health response (`HTTP 200`):

```json
{
  "status": "UP",
  "application": "IdeaBridge"
}
```

---

## 6. Automated Testing

Run the automated JUnit 5 and Spring Boot test suite from the `backend` directory:

```powershell
.\mvnw.cmd test
```

For a full clean build and test run (when the application server is stopped):

```powershell
.\mvnw.cmd clean test
```

**Latest Verified Result:** **58 / 58 tests passed** (`Failures: 0`, `Errors: 0`, `Skipped: 0`, `BUILD SUCCESS`), covering authentication, CSRF/security rules, idea ownership & anonymity, weighted scoring accuracy, self/duplicate evaluation rejection, user dashboard stats, admin moderation workflows, and audit immutability.

---

## 7. Repository & Documentation Overview

```text
ideabridge/
├── backend/                          # Spring Boot 3.4.5 app (Java 21 + static HTML/CSS/JS)
│   ├── .mvn/                         # Maven Wrapper metadata
│   ├── mvnw / mvnw.cmd               # Maven Wrapper scripts
│   ├── pom.xml                       # Maven dependencies & build config
│   └── src/
│       ├── main/java/com/ideabridge/ # config, controller, dto, entity, repository, service
│       ├── main/resources/static/    # 8 HTML pages, css/style.css, css/favicon.svg, hero photo, 5 JS modules
│       └── test/java/com/ideabridge/ # 10 automated test classes (58 tests)
├── database/
│   └── migrations/                   # V001–V004 versioned MySQL scripts
├── docs/
│   ├── final-release-status.md              # Final v1.0.0 release summary (Phases 1–9 & QA)
│   ├── phase-7-final-project-checkpoint.md  # Phase 7 milestone checkpoint & API reference
│   └── *.md                          # Historical Phase 1 planning & architecture docs
├── frontend/                         # Preserved legacy Phase 1 scaffold (unused by current app)
├── .env.example                      # Placeholder environment variable reference
├── .gitignore                        # Ignores target/, application-local.properties, .env
└── README.md
```

### Documentation Links

- **[Final Project Release Status (v1.0.0)](docs/final-release-status.md)** — Complete release summary covering Phases 1–9, UI redesigns, migrations, test results, and known limitations.
- **[Phase 7 Final Project Checkpoint](docs/phase-7-final-project-checkpoint.md)** — Detailed Phase 1–7 checkpoint and REST API endpoint reference.
- Historical planning documents preserved in `docs/`: [Problem Statement](docs/problem-statement.md), [Project Overview](docs/project-overview.md), [Objectives and Scope](docs/objectives-and-scope.md), [Technology Stack](docs/technology-stack.md), [System Architecture](docs/system-architecture.md), [Development Roadmap](docs/development-roadmap.md), and [Codespaces Setup](docs/codespaces-setup.md).
