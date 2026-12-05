# System Architecture

**Official Project Title:** IdeaBridge – A Java-Based Community-Driven Anonymous Idea Sharing and Evaluation Platform  
**Tagline:** Connect Ideas. Discover Potential. Build Innovation.

---

## 1. Three-Tier Architecture

IdeaBridge is designed around a clean **three-tier web architecture** that separates user interface concerns, core business logic, and persistent data storage. This separation improves maintainability, security, testability, and team collaboration.

```text
+-------------------------------------------------------------------+
|                        Presentation Layer                         |
|           React.js, Tailwind CSS, Axios, React Router,            |
|                             Recharts                              |
+---------------------------------+---------------------------------+
                                  |
                         HTTPS / REST APIs (JSON)
                                  |
                                  v
+-------------------------------------------------------------------+
|                        Application Layer                          |
|      Java 21, Spring Boot, Spring Security, Spring Data JPA,      |
|                             Hibernate                             |
|   [Controllers]  --->  [Service Layer]  --->  [JPA Repositories]  |
+---------------------------------+---------------------------------+
                                  |
                              JDBC / ORM
                                  |
                                  v
+-------------------------------------------------------------------+
|                          Database Layer                           |
|                            MySQL 8.x                              |
|  Users | Ideas | Categories | Evaluations | Feedback | Notifications |
+-------------------------------------------------------------------+
```

---

## 2. Presentation Layer

The **Presentation Layer** is implemented using **React.js** (with JavaScript ES6+, HTML5, CSS3, Tailwind CSS, Axios, React Router, and Recharts) and runs in the user's web browser.

### Key Responsibilities

- Render screens for user registration and login.
- Provide structured forms for idea submission and editing.
- Display the anonymous idea discovery feed with search and category filtering.
- Present the four-criterion evaluation interface and constructive feedback form.
- Render leaderboards, rankings, and interactive charts (via Recharts) on the User Dashboard and Admin Dashboard.
- Communicate exclusively with the Spring Boot backend via Axios HTTP requests to REST endpoints.
- Never assume or expose submitter identity on evaluator-facing views—relying strictly on sanitized backend DTO responses.

---

## 3. Application Layer

The **Application Layer** is implemented entirely in **Java 21** using **Spring Boot**, **Spring Security**, **Spring Data JPA**, and **Hibernate**. It acts as the single source of truth for all business rules, security controls, and calculations.

### Internal Layered Structure

- **REST Controllers:** Expose HTTP/JSON endpoints, validate incoming request payloads, and map domain entities to sanitized Data Transfer Objects (DTOs) so submitter identities are never leaked through evaluator-facing APIs.
- **Security Layer (Spring Security):** Authenticates users, secures passwords, enforces authenticated sessions/tokens, and restricts moderation endpoints to administrators.
- **Service Layer:** Implements all domain rules and core workflows:
  - Idea management and category assignment.
  - Anonymity enforcement for discovery and evaluation endpoints.
  - Validation preventing users from evaluating their own ideas.
  - Validation ensuring each user submits at most one evaluation per idea.
  - Weighted score calculation (**Originality 30%**, **Feasibility 25%**, **Usefulness 25%**, **Practical/Social Impact 20%**).
  - Community Contribution Score calculation and leaderboard ranking generation.
  - Constructive feedback handling and administrative content moderation.
- **Repository Layer (Spring Data JPA / Hibernate):** Handles persistence operations, custom queries, filtering, and database transactions against MySQL.

---

## 4. Database Layer

The **Database Layer** uses **MySQL 8.x** to store structured relational data with referential integrity and constraint enforcement.

### Key Responsibilities

- Persist user accounts, credentials (hashed), roles, and contribution metrics.
- Store submitted ideas, category links, moderation statuses, and aggregated score summaries.
- Enforce relational constraints such as foreign keys and uniqueness rules (for example, preventing duplicate evaluations by the same user on the same idea).
- Store constructive community feedback and user notifications reliably.

---

## 5. Architecture Flow

Every user interaction follows a predictable unidirectional request-response pipeline:

```text
React Frontend → REST APIs → Spring Boot Controllers → Service Layer → Spring Data JPA → MySQL Database
```

### Example End-to-End Flow (Submitting an Anonymous Evaluation)

1. An authenticated user views an idea anonymously in the **React Frontend** and submits ratings for Originality, Feasibility, Usefulness, and Practical/Social Impact along with optional constructive feedback.
2. Axios sends an authenticated request to the **Spring Boot REST API**.
3. **Spring Security** verifies the user's identity and authorization.
4. The **Spring Boot Controller** validates the input range and passes the request to the **Service Layer**.
5. The **Service Layer** confirms the evaluator is not the idea's creator, verifies the user has not already evaluated this idea, computes the weighted score (`0.30 * Originality + 0.25 * Feasibility + 0.25 * Usefulness + 0.20 * Practical/Social Impact`), and triggers aggregated score and contribution updates.
6. **Spring Data JPA** persists the evaluation and updated aggregates into the **MySQL Database**.
7. A sanitized JSON response is returned to the **React Frontend** to update the UI without exposing the idea submitter's identity.

---

## 6. Initial Database Entities

At the architectural planning stage, the relational data model is organized around six core conceptual entities (detailed schema design and database tables will be implemented during Phase 1 and subsequent development phases):

| Entity | Conceptual Purpose | Key Relationships |
| :--- | :--- | :--- |
| **Users** | Stores registered community member accounts, authentication credentials, user/admin privilege level, and Community Contribution Score. | Submits many **Ideas**; authors many **Evaluations** and **Feedback** entries; receives many **Notifications**. |
| **Categories** | Defines standardized topic areas used to classify ideas and support category filtering. | Groups many **Ideas**. |
| **Ideas** | Stores submitted concepts including title, description, submission timestamp, moderation status, and calculated aggregate score. | Belongs to one **User** (creator—hidden on evaluator-facing APIs) and one **Category**; receives many **Evaluations** and **Feedback** entries. |
| **Evaluations** | Records a single user's structured scores across Originality (30%), Feasibility (25%), Usefulness (25%), and Practical/Social Impact (20%), plus the computed weighted score. | Links one evaluator **User** to one **Idea** (enforcing uniqueness per user-idea pair and blocking self-evaluation). |
| **Feedback** | Stores constructive written comments submitted by community members to help refine an idea. | Belongs to one **Idea** and one authoring **User**. |
| **Notifications** | Tracks platform updates for users, such as new evaluations received, feedback activity, or moderation notices. | Belongs to one recipient **User** and optionally references a related **Idea**. |
