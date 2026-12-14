# IdeaBridge — Final Project Release Status (v1.0.0)

**Project Title:** IdeaBridge – A Java-Based Community-Driven Anonymous Idea Sharing and Evaluation Platform  
**Tagline:** Connect Ideas. Discover Potential. Build Innovation.  
**Release Date:** 13 December 2026  
**Overall Status:** **Release Ready** — Phases 1–7 (core platform & moderation), Phase 8.2 (Modern SaaS UI), Phase 9A (Editorial Homepage), Phase 9B (Unified Glassmorphism UI), and Final Release Polish completed and verified.

---

## 1. Technology Stack & Architecture

IdeaBridge runs as a single, self-contained Spring Boot monolithic application serving both the static frontend and REST APIs on `http://localhost:8080`. No Node.js runtime, React/Vue/Angular build pipeline, Tailwind/Bootstrap CDN, external Google Fonts, or Docker container is required to run the application.

| Layer | Technology |
| :--- | :--- |
| **Language** | Java 21 (LTS) |
| **Backend Framework** | Spring Boot 3.4.5 |
| **Build Tool** | Maven Wrapper (`backend/mvnw.cmd`, `backend/mvnw`) |
| **Database** | MySQL 8.4 (`ideabridge_db`) |
| **Persistence** | Spring Data JPA & Hibernate (`spring.jpa.hibernate.ddl-auto=none`) |
| **Security** | Spring Security (Session auth, BCrypt, Cookie CSRF, RBAC, `BlockedUserFilter`) |
| **Frontend** | HTML5, CSS3, Vanilla JavaScript (Native Fetch API, 100% local system UI fonts) |
| **Application Server** | Embedded Apache Tomcat (Port `8080`) |
| **Automated Testing** | JUnit 5 & Spring Boot Test (`58 / 58` tests passing) |

```text
Browser (HTML5 / CSS3 / Vanilla JS + Local Editorial Assets)
  → Spring Security (Sessions, CSRF, RBAC, BlockedUserFilter)
  → REST Controllers (/api/**)
  → Service Layer (Business Logic, BigDecimal Weighted Scoring, Moderation Rules)
  → Spring Data JPA Repositories
  → MySQL 8.4 (ideabridge_db, managed via V001–V004 SQL migrations)
```

---

## 2. Completed Development & UI Phases

### Core Platform (Phases 1–7 & 7.1)
- **Phases 1–3 — Foundation & Static Integration:** Java 21 / Spring Boot 3.4.5 setup, Maven Wrapper, MySQL 8.4 connectivity, `/api/health`, and static resource serving from `backend/src/main/resources/static/`.
- **Phase 4 — Authentication & Access Control:** User registration (`USER` default role only; public `ADMIN` registration blocked), BCrypt password hashing, session-based login/logout, `/api/auth/me`, cookie CSRF protection (`XSRF-TOKEN` / `X-XSRF-TOKEN`), `HttpOnly; SameSite=Lax` cookies, and session fixation protection.
- **Phase 5 — Idea Management:** Structured 6-field idea submission (`Title`, `Category`, `Description`, `Problem Statement`, `Proposed Solution`, `Expected Impact`), public anonymous Explore feed with keyword search, category filtering, pagination, and owner-only `My Ideas` editing/deletion.
- **Phase 6 — Anonymous Evaluation & Weighted Scoring:** Server-side `BigDecimal` weighted scoring (`RoundingMode.HALF_UP`, 2 decimal places) across four criteria: **Originality (30%)**, **Feasibility (25%)**, **Usefulness (25%)**, and **Practical / Social Impact (20%)**. Prevents self-evaluation and duplicate evaluations; shows public numerical summaries while keeping written feedback strictly private to idea owners and anonymous.
- **Phase 7 & 7.1 — User Dashboard, Admin Dashboard & Security Hardening:**
  - **User Dashboard (`dashboard.html`):** Profile summary, account status, total ideas submitted, evaluated ideas, evaluations received, average weighted score, evaluations given, recent private anonymous feedback, and recent activity.
  - **Admin Dashboard (`admin-dashboard.html`):** Role-protected (`ROLE_ADMIN`) 5-tab console (**Overview**, **Users**, **Ideas**, **Evaluations**, **Moderation History**) with reversible user block/unblock, idea hide/restore, evaluation hide/restore, mandatory 5–500 character reasons, real-time blocked-user session invalidation, admin self-protection, and append-only `@Immutable` `moderation_logs` (with database-level least-privilege enforcement preventing `UPDATE`/`DELETE` on audit history and `409 Conflict` deletion protection for moderated ideas).

### UI Redesign & Visual Polish (Phases 8.2, 9A, 9B & Release Polish)
- **Phase 8.2 — Modern SaaS UI Redesign (Stages 1–4):** Standardized layout, spacing, WCAG AA contrast, focus-trapped accessible dialogs, `[hidden] { display: none !important; }` cascade safeguard, Admin Ideas single-line ID/badge/button CSS protections, mobile table horizontal scroll containment, and unified footer across all 8 HTML pages.
- **Phase 9A — Editorial Homepage Redesign:** Replaced generic blue gradients with a warm editorial palette (`#F7F5F0` ivory, `#FFFFFF` surfaces, `#1C1917` charcoal, `#2C4A3E` forest-slate accent), added a local 16:9 documentary hero photograph (`css/hero-collaboration.jpg`), centered hero headline/CTAs, relocated the Evaluation Preview card into a dedicated second section (`#evaluation-preview`), introduced the wordmark-only `"IdeaBridge"` brand, and replaced the username pill with a compact account icon and profile dropdown.
- **Phase 9B — Unified Glassmorphism Redesign:**
  - Kept the homepage navigation continuously transparent frosted glass across top, mid-hero, and scrolled light-section states (`.is-over-light`) with zero dividing line.
  - Removed all remaining legacy blue SVG bridge symbols across all 8 HTML pages (`0` logo SVGs remaining) and unified the `"IdeaBridge"` wordmark and accessible `#profile-menu-btn` / `#profile-dropdown` across all 6 navigation pages (`index.html`, `explore.html`, `submit-idea.html`, `my-ideas.html`, `dashboard.html`, `admin-dashboard.html`).
  - Applied restrained warm glassmorphism surfaces to cards, panels, toolbars, segmented tabs, and auth panels while keeping dense tables, forms, modals, and dropdowns near-solid (`0.90–0.96`) for clarity.
  - Scoped subtle `2–3px` hover lift strictly to interactive cards/controls and resolved the `explore.html` search label containing-block issue with `.sr-only`.
- **Final Release Polish:** Added a minimal editorial typographic SVG favicon (`css/favicon.svg`) linked across all 8 HTML pages (served at `HTTP 200` via the existing `/css/**` route without altering `SecurityConfig.java`), added safe placeholder template `application-local.properties.example`, updated documentation, and packaged a clean handover archive.

---

## 3. Database Migrations (`database/migrations/`)

Hibernate automatic schema generation remains disabled (`spring.jpa.hibernate.ddl-auto=none`). All schema evolution is explicitly versioned:

| Migration | File | Summary |
| :--- | :--- | :--- |
| **V001** | `database/migrations/V001__create_users_table.sql` | Creates `users` table (unique email, BCrypt password hash, role). |
| **V002** | `database/migrations/V002__create_ideas_table.sql` | Creates `ideas` table with `ON DELETE RESTRICT` user foreign key and indexes. |
| **V003** | `database/migrations/V003__create_evaluations_table.sql` | Creates `evaluations` table with 1–10 checks, `DECIMAL(4,2)` weighted score, `(idea_id, evaluator_id)` unique constraint, and `ON DELETE RESTRICT` foreign keys. |
| **V004** | `database/migrations/V004__platform_moderation.sql` | Adds user `account_status`, idea/evaluation `moderation_status`, moderation metadata, and append-only `moderation_logs`. |

---

## 4. Verification Summary

### Automated & Static Checks
- **Backend Automated Test Suite (`.\mvnw.cmd test`):** **58 / 58 PASS** (`Failures: 0`, `Errors: 0`, `Skipped: 0`, `BUILD SUCCESS`), covering authentication, CSRF/RBAC security rules, idea ownership & anonymity, weighted scoring, duplicate/self-evaluation prevention, user dashboard aggregation, admin moderation workflows, and audit immutability.
- **JavaScript Syntax (`node --check`):** **5 / 5 PASS** (`app.js`, `auth.js`, `ideas.js`, `dashboard.js`, `admin-dashboard.js`).
- **CSS & HTML Integrity:** Balanced CSS braces, `0` legacy blue gradient remnants, `0` logo SVGs across all 8 HTML pages, `0` broken local asset references, `[hidden] !important` and Admin table single-line rules intact, and `css/favicon.svg` returning `HTTP 200`.

### Completed Read-Only Browser Verification (Desktop `1366×800`, Tablet `768×1024`, Mobile `375×812`)
- **Homepage (`/`):** Persistent transparent frosted-glass navigation verified at top, mid-hero, and scrolled `.is-over-light` states (`0` dividing line), local hero photograph loaded `HTTP 200`, Evaluation Preview section and category filters verified, `0px` horizontal overflow.
- **Explore, Submit Idea, My Ideas, Login & Registration:** Wordmark-only header, glassy surfaces, `.sr-only` search label, modal `Escape` dismissal, password visibility toggle, and responsive stacking verified with `0` JS errors and `0px` overflow.
- **User Dashboard (`ROLE_USER`):** Verified profile summary, all 5 KPI cards, anonymous feedback privacy, recent activity, `#profile-dropdown`, and server-side `HTTP 403` enforcement when attempting to access `/admin-dashboard.html`.
- **Admin Dashboard (`ROLE_ADMIN`):** Verified all 5 tabs (**Overview**, **Users**, **Ideas**, **Evaluations**, **Moderation History**), `#profile-dropdown`, elevated active tab glass styling, read-only Hide Idea moderation dialog (`Escape` cancel), strict submitter and evaluator anonymity (DOM + JSON payloads), roving tabindex keyboard navigation, and mobile contained `.table-wrap` / `.admin-tabs` horizontal scrolling (`0px` page overflow, `0` JS errors).

---

## 5. Known Limitations & Notes

1. **Read-Only Live Browser QA:** Live browser QA intentionally avoided executing destructive/mutating moderation actions or creating test records against real local MySQL data. All mutating authentication, evaluation, ownership, deletion-protection, and moderation workflows are verified by the **58 / 58** automated JUnit/Spring Boot test suite.
2. **Direct `/favicon.ico` Path:** All 8 HTML pages declare `<link rel="icon" type="image/svg+xml" href="css/favicon.svg">`, which browsers fetch at `HTTP 200` for both guests and authenticated users (eliminating browser favicon console errors during normal browsing). Because `SecurityConfig.java` was intentionally kept unchanged during release polish, a manual direct browser navigation to `/favicon.ico` without an HTML page remains subject to Spring Security's default route guard.
3. **Legacy `frontend/` Directory:** The historical Phase 1 `frontend/` scaffold remains preserved in the working repository (not used by the active Spring Boot application, which serves `backend/src/main/resources/static/`).
4. **Local Credentials Handling:** Local MySQL credentials are stored outside version control in `backend/src/main/resources/application-local.properties` (ignored by `.gitignore` and excluded from release archives). Use `backend/src/main/resources/application-local.properties.example` or environment variables when setting up a fresh copy.

---

## 6. Related Documentation

- **[README.md](../README.md)** — Quickstart setup, architecture overview, and testing commands.
- **[Phase 7 Final Project Checkpoint](phase-7-final-project-checkpoint.md)** — Detailed Phase 1–7 milestone checkpoint and complete REST API endpoint reference.
- Historical Phase 1 planning documents in `docs/`: `problem-statement.md`, `project-overview.md`, `objectives-and-scope.md`, `technology-stack.md`, `system-architecture.md`, `development-roadmap.md`, and `codespaces-setup.md`.
