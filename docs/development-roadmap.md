# Development Roadmap

**Official Project Title:** IdeaBridge – A Java-Based Community-Driven Anonymous Idea Sharing and Evaluation Platform  
**Tagline:** Connect Ideas. Discover Potential. Build Innovation.

---

## Current Project Status

**Current Stage:** Documentation and Repository Initialization

- The GitHub repository (`legend17-26/idea-bridge`) has been initialized with core project documentation covering the problem statement, overview, objectives and scope, technology stack, system architecture, and phased roadmap.
- **No application code, database tables, or implementation phases have been started yet.**
- Implementation will proceed sequentially beginning with Phase 1.

---

## Planned Development Phases

IdeaBridge will be developed iteratively across **eight well-defined phases** so each layer of the Java Spring Boot backend, MySQL database, and React.js frontend is built and verified cleanly.

### Phase 1: Project Setup and MySQL Configuration
- Initialize the Maven-based **Java 21 / Spring Boot** backend project and the **React.js** (with Tailwind CSS, Axios, React Router, and Recharts) frontend project.
- Configure local **MySQL 8.x** database connectivity, Spring Data JPA/Hibernate settings, and environment-safe configuration templates (keeping all credentials out of version control).
- Verify clean builds and basic health connectivity between frontend, backend, and database.

### Phase 2: User Authentication and Registration
- Implement user registration and login workflows using **Spring Security**.
- Configure secure password hashing, authentication handling, and role-based access separation between standard registered users and administrators.
- Build the corresponding registration and login views in React.js.

### Phase 3: Idea Submission and Management
- Implement category management and idea submission endpoints in the Spring Boot backend.
- Allow registered users to create, view, and manage their own submitted ideas.
- Build the React.js idea submission form and personal submission management views.

### Phase 4: Anonymous Idea Browsing and Discovery
- Implement evaluator-facing discovery APIs that strictly strip out all creator-identifying fields via dedicated DTOs.
- Add keyword search and category filtering capabilities on the backend and frontend.
- Build the anonymous idea feed and idea detail pages in React.js.

### Phase 5: Evaluation System and Weighted Scoring Algorithm
- Implement the server-side evaluation service in Java Spring Boot enforcing:
  - Prevention of self-evaluation.
  - Strictly one evaluation per user per idea.
  - Weighted scoring across **Originality (30%)**, **Feasibility (25%)**, **Usefulness (25%)**, and **Practical/Social Impact (20%)**.
- Persist evaluation records in MySQL and automatically compute aggregated idea scores on the backend.
- Build the anonymous evaluation interface in React.js.

### Phase 6: Community Feedback and Leaderboard
- Implement constructive community feedback submission and retrieval endpoints.
- Implement backend ranking logic to generate transparent idea leaderboards based on evaluation results.
- Implement the **Community Contribution Score** calculation rewarding active idea submissions and evaluations.
- Build the feedback views and leaderboard UI in React.js.

### Phase 7: User and Admin Dashboards
- Build the **User Dashboard** displaying submitted ideas, received feedback, score breakdowns (visualized with Recharts), and Community Contribution Score.
- Build the **Admin Dashboard** and moderation workflows allowing administrators to review, moderate, and manage ideas and platform content.
- Integrate user notifications for key platform events.

### Phase 8: Testing, Security Verification, and Deployment
- Perform thorough unit, integration, and API testing (including Postman test collections) across all backend services and endpoints.
- Conduct security and anonymity verification—confirming no evaluator-facing API exposes submitter identity, self-evaluation is blocked, duplicate evaluations are rejected, and admin routes are strictly protected.
- Finalize build packaging, deployment documentation, and academic project presentation readiness.

---

## Roadmap Summary Table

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
