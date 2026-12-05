# IdeaBridge

**Connect Ideas. Discover Potential. Build Innovation.**

> **Official Project Title:** IdeaBridge – A Java-Based Community-Driven Anonymous Idea Sharing and Evaluation Platform

---

## Project Overview

**IdeaBridge** is a Java-based, community-driven web platform designed to provide a fair, structured, and unbiased environment where registered users can share innovative ideas and evaluate ideas contributed by others.

Rather than dividing users into permanent contributor or evaluator roles, every registered community member participates as both an **Idea Contributor** and an **Idea Evaluator**. To prevent identity- or popularity-based bias, the platform conceals the creator's identity during the evaluation process so every idea is judged strictly on its merit.

---

## Problem Statement Summary

In many digital communities and idea-sharing environments, promising ideas are overlooked because evaluation is influenced by the creator's identity, reputation, popularity, or social reach rather than the actual strength of the idea. Contributors often struggle to find a centralized space that offers:

- Equal opportunities to present innovative concepts.
- Unbiased evaluation independent of the author's identity or status.
- Structured, constructive community feedback.
- A transparent scoring framework based on clear evaluation metrics.
- Dual participation as both contributors and evaluators.

For the full background and analysis, see [Problem Statement](docs/problem-statement.md).

---

## Proposed Solution

IdeaBridge addresses these challenges through a centralized three-tier web platform powered by a **Java and Spring Boot** backend:

- **Anonymous Evaluation:** Submitter identities are hidden across all evaluator-facing views and APIs so ideas are evaluated purely on quality and potential.
- **Structured Weighted Scoring:** Every evaluation is scored across four predefined criteria:
  - **Originality** – 30%
  - **Feasibility** – 25%
  - **Usefulness** – 25%
  - **Practical/Social Impact** – 20%
- **Automated Backend Calculation:** The Java Spring Boot backend computes weighted scores, enforces one evaluation per user per idea, blocks self-evaluation, collects constructive feedback, and generates transparent leaderboards.

---

## Main Features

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

## Technology Stack

| Layer | Technologies |
| :--- | :--- |
| **Backend** | Java 21, Spring Boot, Spring Security, Spring Data JPA, Hibernate, Maven |
| **Frontend** | React.js, JavaScript ES6+, HTML5, CSS3, Tailwind CSS, Axios, React Router, Recharts |
| **Database** | MySQL 8.x |
| **Development Tools** | IntelliJ IDEA, Visual Studio Code, MySQL Workbench, Postman, Git, GitHub |

> **Backend Architecture Policy:** The entire backend is planned exclusively in **Java and Spring Boot**. See [Technology Stack](docs/technology-stack.md) for detailed rationales.

---

## Architecture Overview

IdeaBridge follows a clean **three-tier web architecture**:

- **Presentation Layer (React.js):** User interface for registration, login, idea submission, anonymous browsing, evaluation forms, leaderboards, and user/admin dashboards.
- **Application Layer (Java Spring Boot):** RESTful backend handling authentication, authorization, idea management, anonymity enforcement, weighted score calculations, feedback processing, ranking generation, and moderation.
- **Database Layer (MySQL 8.x):** Relational data storage for users, ideas, categories, evaluations, feedback, and notifications.

### Architecture Flow

```text
React Frontend → REST APIs → Spring Boot Controllers → Service Layer → Spring Data JPA → MySQL Database
```

For full architectural details and initial conceptual entities, see [System Architecture](docs/system-architecture.md).

---

## Development Phases

IdeaBridge is planned across eight structured development phases:

| Phase | Milestone | Status |
| :---: | :--- | :--- |
| — | Documentation and Repository Initialization | Completed |
| 1 | Project Setup and MySQL Configuration | Planned |
| 2 | User Authentication and Registration | Planned |
| 3 | Idea Submission and Management | Planned |
| 4 | Anonymous Idea Browsing and Discovery | Planned |
| 5 | Evaluation System and Weighted Scoring Algorithm | Planned |
| 6 | Community Feedback and Leaderboard | Planned |
| 7 | User and Admin Dashboards | Planned |
| 8 | Testing, Security Verification, and Deployment | Planned |

See [Development Roadmap](docs/development-roadmap.md) for detailed phase descriptions.

---

## Repository Structure

```text
idea-bridge/
├── README.md
├── .gitignore
└── docs/
    ├── problem-statement.md
    ├── project-overview.md
    ├── objectives-and-scope.md
    ├── technology-stack.md
    ├── system-architecture.md
    └── development-roadmap.md
```

### Documentation Index

- [Problem Statement](docs/problem-statement.md) – Context, existing challenges, proposed solution, and expected outcomes.
- [Project Overview](docs/project-overview.md) – Platform workflow, user and admin capabilities, core rules, and unique value proposition.
- [Objectives and Scope](docs/objectives-and-scope.md) – Primary project objectives, functional scope, boundaries, and expected benefits.
- [Technology Stack](docs/technology-stack.md) – Detailed breakdown of backend, frontend, database, and tooling choices.
- [System Architecture](docs/system-architecture.md) – Three-tier architecture, request flow, and conceptual database entities.
- [Development Roadmap](docs/development-roadmap.md) – Phased delivery plan from Phase 1 through Phase 8.

---

## Current Project Status

**Current Stage:** Documentation and Repository Initialization

- Core project documentation and repository structure have been established.
- Application implementation (Phase 1 onward) has **not** yet started.
- A project license decision is currently pending; no `LICENSE` file has been added yet.

---

## Following Project Progress

1. **Explore the Documentation:** Start with the files in the [`docs/`](docs/) directory to understand the problem statement, system rules, architecture, and roadmap.
2. **Track Milestones:** Follow updates against the eight phases outlined in [Development Roadmap](docs/development-roadmap.md).
3. **Review Commit History:** Watch the [`main`](https://github.com/legend17-26/idea-bridge/commits/main) branch on GitHub for phase-by-phase progress and team contributions.
4. **Collaborating as a Team Member:** Clone the repository using your own GitHub account, pull the latest changes from `main`, and follow standard Git workflows when contributing during upcoming development phases.
