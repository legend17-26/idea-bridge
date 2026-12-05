# Project Overview

**Official Project Title:** IdeaBridge – A Java-Based Community-Driven Anonymous Idea Sharing and Evaluation Platform  
**Tagline:** Connect Ideas. Discover Potential. Build Innovation.

---

## 1. Project Concept

**IdeaBridge** is a community-driven web platform where registered members share innovative ideas and evaluate ideas submitted by peers in an anonymous, structured, and transparent manner.

The core philosophy of IdeaBridge is simple: **ideas should be judged on their merit, not on the identity or popularity of the person presenting them.** By decoupling idea evaluation from author identity and applying a consistent weighted scoring rubric, IdeaBridge creates a level playing field for innovation.

---

## 2. How the Platform Works

IdeaBridge operates through a clear end-to-end community lifecycle:

1. **Account Creation and Sign-In:** A user registers and logs in securely through the platform's authentication system.
2. **Idea Submission:** Any registered user can submit an idea with structured details (such as title, description, and category).
3. **Anonymous Discovery:** Submitted ideas appear in the community feed with the creator's identity completely hidden from other users. Users can search and filter ideas by category to find topics of interest.
4. **Structured Evaluation:** Registered users evaluate ideas submitted by others using four predefined weighted criteria:
   - **Originality** – 30%
   - **Feasibility** – 25%
   - **Usefulness** – 25%
   - **Practical/Social Impact** – 20%
5. **Constructive Feedback:** Alongside criterion scores, evaluators can provide written constructive feedback to help improve the concept.
6. **Automated Weighted Scoring and Ranking:** The Java Spring Boot backend calculates the weighted score for each evaluation, aggregates community scores, updates the user's Community Contribution Score, and ranks top ideas on the leaderboard.
7. **Insights and Moderation:** Contributors review scores and feedback on their personal dashboard, while administrators oversee content quality and moderation through the Admin Dashboard.

---

## 3. User Capabilities

Every registered user participates dynamically as both an **Idea Contributor** and an **Idea Evaluator** and can:

- Register a new account and sign in securely.
- Submit new ideas and organize them under relevant categories.
- Browse community-submitted ideas anonymously without seeing author identities.
- Search for ideas and filter listings by category.
- Evaluate ideas submitted by other users across all four weighted criteria.
- Leave constructive community feedback on ideas.
- View aggregated scores and explore the platform leaderboard and rankings.
- Track their own submitted ideas, received feedback, evaluation history, and Community Contribution Score via the User Dashboard.

---

## 4. Administrator Capabilities

Administrators ensure platform integrity, fairness, and healthy community standards through dedicated administrative tools:

- Access the Admin Dashboard to monitor platform activity and content.
- Review and moderate submitted ideas and community feedback.
- Manage categories and platform content to keep submissions organized and compliant with community guidelines.
- Take moderation actions on inappropriate, duplicate, or policy-violating content.

---

## 5. Important Platform Rules

To preserve fairness, anonymity, and data integrity, IdeaBridge enforces the following non-negotiable system rules:

1. **Dual Participation:** Every registered user can both submit ideas and evaluate ideas.
2. **No Permanent Sub-Roles:** There are no permanent contributor-only or evaluator-only user roles.
3. **No Self-Evaluation:** Users are strictly prevented from evaluating their own submitted ideas.
4. **Single Evaluation Limit:** Each user can submit at most one evaluation per idea.
5. **Strict API-Level Anonymity:** Submitter identity must never be exposed through evaluator-facing APIs or views.
6. **Standardized Criteria:** All evaluations must use the predefined weighted criteria (Originality 30%, Feasibility 25%, Usefulness 25%, Practical/Social Impact 20%).
7. **Backend-Controlled Calculations:** All weighted score calculations, aggregations, contribution scores, and leaderboard rankings must be computed exclusively by the Java Spring Boot backend.
8. **Administrative Moderation:** Administrators retain the authority to moderate ideas and manage platform content.

---

## 6. Unique Selling Point

IdeaBridge distinguishes itself from general-purpose forums, suggestion boxes, and social networks through the combination of three core design choices:

- **True Meritocracy via Anonymity:** Hiding author identities at the API and UI layers eliminates popularity bias during evaluation.
- **Balanced Dual-Role Community:** Requiring no separation between contributors and evaluators fosters a reciprocal culture where innovators also serve as peer reviewers.
- **Transparent Weighted Evaluation Framework:** Replacing simple likes or upvotes with a four-criterion weighted rubric (Originality, Feasibility, Usefulness, and Practical/Social Impact) paired with constructive feedback produces meaningful, actionable rankings rather than popularity contests.
