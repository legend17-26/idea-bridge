# Technology Stack

**Official Project Title:** IdeaBridge – A Java-Based Community-Driven Anonymous Idea Sharing and Evaluation Platform  
**Tagline:** Connect Ideas. Discover Potential. Build Innovation.

---

## 1. Backend Technologies

The backend of IdeaBridge is planned **exclusively in Java and Spring Boot**. Alternative backend runtimes or frameworks (such as Python, Flask, Django, PHP, Firebase, or Node.js) will not be used for server-side logic.

| Technology | Role in IdeaBridge |
| :--- | :--- |
| **Java 21** | Long-Term Support (LTS) Java platform providing modern language features, strong static typing, and high reliability for core business logic. |
| **Spring Boot** | Core application framework for building RESTful web services, managing dependency injection, configuration, and layered backend architecture. |
| **Spring Security** | Handles authentication, password hashing, role-based authorization (standard users vs. administrators), and endpoint access protection. |
| **Spring Data JPA** | Simplifies relational data access through repository abstractions, derived queries, pagination, and transaction management. |
| **Hibernate** | Object-Relational Mapping (ORM) provider mapping Java domain models to MySQL relational tables. |
| **Maven** | Standard Java build automation and dependency management tool ensuring consistent builds across team environments. |

---

## 2. Frontend Technologies

The frontend provides an interactive, responsive single-page web experience that communicates with the Spring Boot backend over REST APIs.

| Technology | Role in IdeaBridge |
| :--- | :--- |
| **React.js** | Component-based UI library for building modular views including idea feeds, evaluation forms, leaderboards, and dashboards. |
| **JavaScript ES6+** | Modern JavaScript syntax and features powering client-side interactivity and state handling. |
| **HTML5** | Semantic markup structure for accessible web pages and forms. |
| **CSS3** | Core styling standards complementing utility-first styles and responsive layouts. |
| **Tailwind CSS** | Utility-first CSS framework enabling rapid, consistent, and responsive UI styling across all views. |
| **Axios** | Promise-based HTTP client used by the React frontend to communicate cleanly with Spring Boot REST APIs. |
| **React Router** | Client-side routing library managing navigation between discovery feeds, idea details, evaluation workflows, leaderboards, and dashboards. |
| **Recharts** | React charting library for visualizing evaluation score breakdowns, contribution statistics, and dashboard analytics. |

---

## 3. Database

| Technology | Role in IdeaBridge |
| :--- | :--- |
| **MySQL 8.x** | Relational Database Management System (RDBMS) storing structured platform data—including users, ideas, categories, evaluations, feedback, and notifications—with strong referential integrity and constraint enforcement. |

---

## 4. Development Tools

| Tool | Purpose |
| :--- | :--- |
| **IntelliJ IDEA** | Primary Java IDE for developing, debugging, and managing the Spring Boot and Maven backend. |
| **Visual Studio Code** | Lightweight code editor for building and maintaining the React.js frontend and project documentation. |
| **MySQL Workbench** | Visual database design, inspection, and query administration tool for MySQL 8.x. |
| **Postman** | API testing tool for verifying Spring Boot REST endpoints, authentication flows, and anonymity rules during development. |
| **Git** | Distributed version control system enabling clean branching, commit history, and collaborative development. |
| **GitHub** | Remote repository hosting and team collaboration platform (`legend17-26/idea-bridge`). |

---

## 5. Reason for Selecting This Stack

1. **Strong Type Safety and Enterprise Reliability (Java 21 + Spring Boot):** IdeaBridge enforces strict business rules—such as preventing self-evaluation, guaranteeing one evaluation per user per idea, shielding author identities on evaluator-facing APIs, and computing weighted scores reliably. Java's compile-time type safety and Spring Boot's structured Controller–Service–Repository architecture make these rules clear, testable, and maintainable.
2. **Built-In Security Foundation (Spring Security):** Protecting user credentials, enforcing authenticated access, and separating administrative moderation endpoints from standard user actions are natively supported by Spring Security.
3. **Relational Integrity for Structured Evaluations (MySQL 8.x + Spring Data JPA/Hibernate):** IdeaBridge relies on well-defined relationships between users, ideas, categories, evaluations, feedback, and notifications, along with uniqueness constraints (such as one evaluation per user per idea). A relational database like MySQL 8.x is a natural fit.
4. **Responsive, Data-Rich User Interface (React.js + Tailwind CSS + Recharts):** Dashboards, filtered idea feeds, evaluation forms, and score breakdown charts benefit from React's reusable component model, Tailwind CSS's consistent design utilities, and Recharts' clean visual components.
5. **Clear Separation of Concerns:** Decoupling the React.js frontend from the Java Spring Boot REST backend allows team members to collaborate effectively across frontend, backend, and database tasks using industry-standard tooling.
6. **Academic and Industry Alignment:** The Java Spring Boot, React.js, and MySQL stack directly mirrors widely adopted enterprise engineering practices, making IdeaBridge both a strong college mini project and a valuable portfolio foundation.
