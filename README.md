# IdeaBridge

**Connect Ideas. Discover Potential. Build Innovation.**

> **Official Project Title:** IdeaBridge – A Java-Based Community-Driven Anonymous Idea Sharing and Evaluation Platform

---

## 1. Project Introduction

**IdeaBridge** is a Java-based, community-driven web platform designed to provide a fair, structured, and unbiased environment where registered users can share innovative ideas and evaluate ideas contributed by others.

Rather than dividing users into permanent contributor or evaluator roles, every registered community member participates as both an **Idea Contributor** and an **Idea Evaluator**. To prevent identity- or popularity-based bias, the platform conceals the creator's identity during the evaluation process so every idea is judged strictly on its merit.

### Problem Statement Summary

In many digital communities, promising ideas are overlooked because evaluation is influenced by the creator's identity, reputation, or popularity rather than the actual strength of the idea. IdeaBridge addresses this by hiding author identities across evaluator-facing APIs and applying four predefined weighted criteria:

- **Originality** – 30%
- **Feasibility** – 25%
- **Usefulness** – 25%
- **Practical/Social Impact** – 20%

For the full background and analysis, see [Problem Statement](docs/problem-statement.md).

### Main Planned Features

1. **User Registration and Login** – Secure account creation and authentication for community members.
2. **Idea Submission** – Structured submission workflow allowing registered users to share ideas across categories.
3. **Anonymous Idea Discovery** – Browse community-submitted ideas without revealing submitter identities.
4. **Search and Category Filtering** – Locate ideas efficiently by keywords and topic categories.
5. **Anonymous Idea Evaluation** – Rate other users' ideas fairly using the four predefined weighted criteria.
6. **Weighted Score Calculation** – Automated server-side computation of overall idea scores.
7. **Community Feedback** – Constructive written feedback to help contributors refine and strengthen their concepts.
8. **Leaderboard and Idea Rankings** – Transparent rankings surfacing top-performing ideas based on evaluation results.
9. **User Dashboard** – Personal overview for tracking submitted ideas, received feedback, and evaluation activity.
10. **Community Contribution Score** – Recognition metric reflecting a user's active participation in sharing and evaluating ideas.
11. **Admin Dashboard and Content Moderation** – Administrative oversight for moderating ideas and maintaining platform integrity.

---

## 2. Technology Stack

| Layer | Technologies |
| :--- | :--- |
| **Backend** | Java 21, Spring Boot 3.4.5, Spring Web, Spring Security, Spring Data JPA, Hibernate, MySQL Connector/J, Maven |
| **Frontend** | React.js, Vite, JavaScript ES6+, HTML5, CSS3, Tailwind CSS, Axios, React Router, Recharts |
| **Database** | MySQL 8.x |
| **Cloud Dev Environment** | GitHub Codespaces (Ubuntu 24.04 Dev Container + Docker Compose MySQL 8.4) |
| **Development Tools** | VS Code (Browser / Codespaces), IntelliJ IDEA, Postman, Git, GitHub |

> **Backend Architecture Policy:** The entire backend is built exclusively in **Java and Spring Boot**. Node.js and npm are used strictly as frontend development tools for React and Vite. See [Technology Stack](docs/technology-stack.md) for detailed rationales.

---

## 3. Architecture Overview

IdeaBridge follows a clean **three-tier web architecture**:

- **Presentation Layer (React.js + Vite):** User interface for registration, login, idea submission, anonymous browsing, evaluation forms, leaderboards, and user/admin dashboards.
- **Application Layer (Java 21 + Spring Boot):** RESTful backend handling authentication, authorization, idea management, anonymity enforcement, weighted score calculations, feedback processing, ranking generation, and moderation.
- **Database Layer (MySQL 8.x):** Relational data storage for users, ideas, categories, evaluations, feedback, and notifications.

### Architecture Flow

```text
React Frontend → REST APIs → Spring Boot Controllers → Service Layer → Spring Data JPA → MySQL Database
```

For full architectural details and initial conceptual entities, see [System Architecture](docs/system-architecture.md).

---

## 4. GitHub Codespaces Setup (Recommended — No Local Installs)

IdeaBridge is pre-configured for **100% browser-based development** using **GitHub Codespaces**. You do **not** need to install JDK 21, Apache Maven, MySQL Server, or MySQL Workbench on your local computer.

### Launch in 3 Steps

1. Open https://github.com/legend17-26/idea-bridge on GitHub.
2. Click **`<> Code`** → **Codespaces** → **Create codespace on main**.
3. Wait for `.devcontainer/setup.sh` to finish installing dependencies and verifying Java 21, Maven 3.9+, Node.js LTS, and MySQL 8.4 connectivity.

For a beginner-friendly, step-by-step walkthrough, see **[GitHub Codespaces Setup Guide](docs/codespaces-setup.md)**.

### Forwarded Ports in Codespaces

| Service | Port | Access |
| :--- | :---: | :--- |
| **React Frontend (Vite)** | `5173` | Forwarded for browser access via the Codespaces **Ports** tab |
| **Spring Boot Backend** | `8080` | Forwarded for browser access via the Codespaces **Ports** tab |
| **MySQL 8 Service** | `3306` | **Private internal service only** (`mysql:3306` inside Docker network) |

---

## 5. How to Start the Frontend

Inside a Codespaces terminal:

```bash
cd frontend
npm install
npm run dev
```

*(Or from the repository root: `make frontend`)*

- **Production build check:**
  ```bash
  cd frontend
  npm run build
  ```
- Vite listens on **`0.0.0.0:5173`** and proxies `/api/*` requests directly to Spring Boot (`127.0.0.1:8080`), so the frontend communicates cleanly with the backend in GitHub Codespaces without hardcoded `localhost` issues.
- Open the frontend via the **Ports** tab in Codespaces (port `5173` → Globe icon).

---

## 6. How to Start the Backend

Inside a second Codespaces terminal:

```bash
cd backend
mvn spring-boot:run
```

*(Or from the repository root: `make backend`)*

- **Run backend unit tests:**
  ```bash
  cd backend
  mvn clean test
  ```
  *(Or `make backend-test`)*
- Spring Boot runs on port **`8080`** and connects automatically to the internal MySQL 8.4 container (`mysql:3306`).

---

## 7. MySQL Configuration

- **In GitHub Codespaces:** Managed automatically by `.devcontainer/docker-compose.yml` running `mysql:8.4` with UTF-8 (`utf8mb4`), a persistent Docker volume (`mysql-data`), health checks, and private networking (not exposed publicly).
- **Database Name:** `ideabridge_db`
- **Application User:** `ideabridge_user`
- **Hibernate Mode (Phase 1):** `spring.jpa.hibernate.ddl-auto=none` — no application tables are created or dropped automatically in Phase 1.
- **Verify MySQL connection inside Codespaces:**
  ```bash
  make db-check
  ```
- See [database/README.md](database/README.md) for both Codespaces and optional local MySQL 8.x instructions.

---

## 8. Environment Variables and Secrets Setup

Spring Boot does **not** rely on automatic `.env` loading; all database settings are supplied via real container/Codespaces environment variables:

| Variable | Default in Codespaces | Description |
| :--- | :--- | :--- |
| `DB_HOST` | `mysql` | Internal Docker Compose MySQL hostname |
| `DB_PORT` | `3306` | MySQL internal port |
| `DB_NAME` | `ideabridge_db` | Target MySQL database |
| `DB_USERNAME` | `ideabridge_user` | Dedicated application MySQL user |
| `DB_PASSWORD` | Codespaces Secret or auto-generated per-Codespace secret | Application MySQL password (never committed) |
| `FRONTEND_URL` | `http://localhost:5173` | Additional allowed CORS origin (Codespaces `https://*.app.github.dev` is also allowed) |

### Configuring a GitHub Codespaces Secret (Optional)

1. Go to GitHub **Settings** → **Codespaces** → **Secrets** → **New secret**.
2. Add `DB_PASSWORD` with your chosen password and grant access to `legend17-26/idea-bridge`.
3. If `DB_PASSWORD` is not set as a secret, `.devcontainer/devcontainer.json` automatically generates a random password locally in the Git-ignored `.devcontainer/.env` file so the Codespace still starts cleanly with zero hardcoded credentials in Git.

See [.env.example](.env.example) for the complete reference template. **Never commit `.env`, `.devcontainer/.env`, `application-local.properties`, or real passwords.**

---

## 9. Health Endpoint Testing

Only `GET /api/health` is publicly accessible during Phase 1; all other routes remain protected by Spring Security until Phase 2.

### Via Terminal (inside Codespaces)
```bash
curl http://localhost:8080/api/health
```
Or through the Vite frontend proxy (with both servers running):
```bash
curl http://localhost:5173/api/health
```

### Expected Response (`200 OK`)
```json
{
  "status": "UP",
  "application": "IdeaBridge"
}
```

### Via Browser
Open the Codespaces forwarded URL for port `8080` (or `5173`) from the **Ports** tab and append `/api/health`.

---

## 10. Troubleshooting

| Issue | Resolution |
| :--- | :--- |
| **Backend fails to connect to MySQL** | Run `make db-check` in the Codespaces terminal to verify MySQL is reachable. If you updated a `DB_PASSWORD` Codespaces Secret after creation, re-run `bash .devcontainer/setup.sh` or rebuild the container. |
| **Frontend `/api/health` returns `502` or proxy error** | Ensure the Spring Boot backend (`cd backend && mvn spring-boot:run`) is running in a separate terminal before calling `/api/health` via port `5173`. |
| **Other `/api/*` endpoints return `401 Unauthorized`** | Expected in Phase 1. Spring Security protects all endpoints except `GET /api/health` until Phase 2 authentication is implemented. |
| **Ports `5173` or `8080` not opening in browser** | Open the **Ports** tab in VS Code inside Codespaces, verify the service is running, and click the Globe icon next to the port. |
| **Container or tool issue in Codespaces** | Open Command Palette (`Ctrl+Shift+P`) → **Codespaces: Rebuild Container**. Persisted database data in `mysql-data` is retained. |

---

## Repository Structure

```text
idea-bridge/
├── .devcontainer/
│   ├── devcontainer.json
│   ├── Dockerfile
│   ├── docker-compose.yml
│   └── setup.sh
├── backend/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/ideabridge/
│   │   │   │   ├── config/
│   │   │   │   ├── controller/
│   │   │   │   └── IdeaBridgeApplication.java
│   │   │   └── resources/
│   │   │       └── application.properties
│   │   └── test/
│   ├── pom.xml
│   └── README.md
├── frontend/
│   ├── public/
│   ├── src/
│   │   ├── assets/
│   │   ├── components/
│   │   ├── context/
│   │   ├── hooks/
│   │   ├── pages/
│   │   ├── services/
│   │   ├── utils/
│   │   ├── App.jsx
│   │   ├── main.jsx
│   │   └── index.css
│   ├── index.html
│   ├── package.json
│   ├── vite.config.js
│   └── README.md
├── database/
│   ├── init/
│   │   └── 01-init-db.sql
│   ├── schema/
│   ├── migrations/
│   ├── seeds/
│   └── README.md
├── docs/
│   ├── problem-statement.md
│   ├── project-overview.md
│   ├── objectives-and-scope.md
│   ├── technology-stack.md
│   ├── system-architecture.md
│   ├── development-roadmap.md
│   └── codespaces-setup.md
├── Makefile
├── .env.example
├── .gitattributes
├── .gitignore
└── README.md
```

### Documentation Index

- [Codespaces Setup Guide](docs/codespaces-setup.md) – Step-by-step browser development guide for GitHub Codespaces.
- [Problem Statement](docs/problem-statement.md) – Context, existing challenges, proposed solution, and expected outcomes.
- [Project Overview](docs/project-overview.md) – Platform workflow, user and admin capabilities, core rules, and unique value proposition.
- [Objectives and Scope](docs/objectives-and-scope.md) – Primary project objectives, functional scope, boundaries, and expected benefits.
- [Technology Stack](docs/technology-stack.md) – Detailed breakdown of backend, frontend, database, and tooling choices.
- [System Architecture](docs/system-architecture.md) – Three-tier architecture, request flow, and conceptual database entities.
- [Development Roadmap](docs/development-roadmap.md) – Phased delivery plan from Phase 1 through Phase 8.
- [Backend Guide](backend/README.md) – Spring Boot setup, build, and test commands.
- [Frontend Guide](frontend/README.md) – React + Vite setup and development scripts.
- [Database Guide](database/README.md) – MySQL 8.x configuration for Codespaces and local development.

---

## Development Phases & Current Status

| Phase | Milestone | Status |
| :---: | :--- | :--- |
| — | Documentation and Repository Initialization | Completed |
| 1 | Project Setup, MySQL Configuration & GitHub Codespaces Setup | Ready for Verification |
| 2 | User Authentication and Registration | Planned |
| 3 | Idea Submission and Management | Planned |
| 4 | Anonymous Idea Browsing and Discovery | Planned |
| 5 | Evaluation System and Weighted Scoring Algorithm | Planned |
| 6 | Community Feedback and Leaderboard | Planned |
| 7 | User and Admin Dashboards | Planned |
| 8 | Testing, Security Verification, and Deployment | Planned |

- Application entities, authentication logic, and business features have **not** started yet and will begin in Phase 2 upon approval.
- A project license decision is still pending; no `LICENSE` file has been added yet.
