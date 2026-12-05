# Objectives and Scope

**Official Project Title:** IdeaBridge – A Java-Based Community-Driven Anonymous Idea Sharing and Evaluation Platform  
**Tagline:** Connect Ideas. Discover Potential. Build Innovation.

---

## 1. Primary Objectives

The IdeaBridge project is guided by ten core objectives:

1. **Develop a centralized platform for sharing innovative ideas** so contributors have a dedicated, organized space to publish concepts.
2. **Provide equal opportunities for registered users to contribute ideas** regardless of personal reputation, background, or social standing.
3. **Maintain anonymity during idea evaluation** by ensuring submitter identities are concealed throughout evaluator-facing experiences and APIs.
4. **Enable structured evaluation using predefined criteria** covering Originality (30%), Feasibility (25%), Usefulness (25%), and Practical/Social Impact (20%).
5. **Calculate weighted scores automatically** on the Java Spring Boot backend to guarantee accuracy, consistency, and tamper resistance.
6. **Allow users to provide constructive feedback** alongside numerical ratings to help creators refine their ideas.
7. **Generate leaderboards based on evaluation results** to transparently surface the highest-scoring ideas.
8. **Provide dashboards for contributors and administrators** to visualize personal activity, community metrics, and content moderation controls.
9. **Maintain secure authentication and authorization** using Spring Security to protect accounts, enforce access rules, and separate standard user and admin privileges.
10. **Encourage community-driven innovation and collaboration** through dual participation as contributors and evaluators and recognition via a Community Contribution Score.

---

## 2. Functional Scope

The planned functional scope of IdeaBridge encompasses eleven major feature areas:

| # | Feature Area | Scope Summary |
| :---: | :--- | :--- |
| 1 | **User Registration and Login** | Account creation, credential validation, and secure session/token-based authentication. |
| 2 | **Idea Submission** | Creating and managing submitted ideas with title, description, category assignment, and metadata. |
| 3 | **Anonymous Idea Discovery** | Community feed displaying ideas without exposing creator identity to evaluators. |
| 4 | **Search and Category Filtering** | Keyword search and category-based filtering to help users explore relevant ideas. |
| 5 | **Anonymous Idea Evaluation** | Submitting a single structured evaluation per idea (excluding one's own ideas) using the four weighted criteria. |
| 6 | **Weighted Score Calculation** | Server-side calculation of individual weighted evaluation scores and overall idea ratings. |
| 7 | **Community Feedback** | Submitting and viewing constructive written feedback associated with evaluated ideas. |
| 8 | **Leaderboard and Idea Rankings** | Ranked views highlighting top-performing ideas computed from evaluation results. |
| 9 | **User Dashboard** | Personalized view of submitted ideas, evaluation statistics, received feedback, and activity summaries. |
| 10 | **Community Contribution Score** | Backend-computed metric rewarding active community engagement in contributing and evaluating ideas. |
| 11 | **Admin Dashboard and Content Moderation** | Moderation tools for reviewing reported or flagged ideas, managing categories, and overseeing platform content. |

### Core System Constraints in Scope

- Every registered user can both submit and evaluate ideas (no permanent contributor or evaluator roles).
- Users cannot evaluate their own ideas and may submit only one evaluation per idea.
- Submitter identity is strictly withheld from evaluator-facing APIs.
- All scoring and ranking logic is executed exclusively in the Java Spring Boot backend.

---

## 3. Out-of-Scope Features

To keep the college mini project focused, maintainable, and aligned with academic timelines, the following items are explicitly **out of scope** for the planned implementation:

- **AI-Powered or Automated Scoring/Moderation:** All idea evaluations, written feedback, and moderation decisions are strictly human and community-driven.
- **Financial Crowdfunding or Payment Processing:** The platform does not handle investments, donations, bounties, or financial transactions.
- **Intellectual Property (IP) Filing or Legal Protection:** IdeaBridge does not provide patent filing, copyright registration, or legal non-disclosure workflows.
- **Native Mobile Applications:** The target client is a responsive React.js web application; dedicated Android or iOS native apps are not part of this release.
- **Real-Time Private Chat or Video Conferencing:** Community interaction is centered around structured evaluations and constructive feedback rather than direct messaging.
- **Third-Party Social Media Integrations or OAuth Providers:** Authentication is managed natively through the Spring Security backend.
- **Multi-Tenant Enterprise Deployment or Microservices Architecture:** The platform is designed as a clean, well-structured three-tier monolithic Spring Boot application.

---

## 4. Expected Benefits

- **For Idea Contributors:** A fair, low-barrier environment to present concepts without fear of identity bias, paired with structured quantitative scores and actionable peer feedback.
- **For Idea Evaluators:** A clear evaluation rubric that simplifies reviewing diverse concepts while recognizing active reviewing through the Community Contribution Score.
- **For the Community:** Transparent leaderboards that elevate genuinely strong ideas based on originality, feasibility, usefulness, and practical/social impact.
- **For Administrators:** Centralized moderation and visibility into community activity to maintain high discussion quality.
- **For the Development Team:** Hands-on experience designing and implementing a full-stack Java Spring Boot, React.js, and MySQL web application following disciplined software engineering practices.
