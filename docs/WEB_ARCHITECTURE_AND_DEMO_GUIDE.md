# QuizForge — Servlet Web Architecture & University Demonstration Guide

## 1. Project Overview

**QuizForge** is a dual-interface **Java Online Quiz Platform** backed by a shared **JDBC + MySQL 8.0** service and data-access layer:

1. **Jakarta Servlet Web Application** (new on `quizforge-servlet-upgrade`): Built with **Jakarta Servlet 6.0**, **JSP 3.1**, **JSTL 3.0**, **Apache Tomcat 10.1**, HTML5, CSS3, and vanilla JavaScript.
2. **Java Swing Desktop Application** (preserved intact): Runs from `com.quizplatform.Main` and shares the exact same business services, models, and JDBC DAOs.

---

## 2. MVC & Layered Architecture

```mermaid
flowchart TD
    Browser["Web Browser / HTTP Client"] --> Filter["AuthenticationFilter (/*) <br/> Encoding, Session Auth, RBAC, CSRF, ThreadLocal Context"]
    Filter --> Servlets["Servlet Controllers (com.quizplatform.web.servlet.*)<br/>doGet() / doPost(), Validation, PRG Redirects, Forwarding"]
    Swing["Java Swing Desktop UI (Main.java)"] --> Services
    Servlets --> Services["Service Layer (com.quizplatform.service.*)<br/>Business Logic, Authorization, AttemptSubmissionCoordinator"]
    Servlets --> Views["JSP Views (/WEB-INF/views/**) + JSTL + CSS/JS<br/>Pure Presentation (Zero SQL / Zero Business Logic)"]
    Services --> DAOs["JDBC DAO Layer (com.quizplatform.dao.*)<br/>PreparedStatement, Transactions, Connection Management"]
    DAOs --> MySQL[("MySQL 8.0 Database<br/>quiz_platform (10 Tables)")]
```

### Layer Separation
- **Controller Layer (`com.quizplatform.web.servlet.*` & `com.quizplatform.web.filter.*`)**: Handles HTTP `GET`/`POST`, parameter parsing, CSRF verification, session attributes, flash messages, and dispatching to JSPs or redirecting.
- **View Layer (`src/main/webapp/WEB-INF/views/**` & `assets/`)**: Pure JSP + JSTL presentation templates (`<c:out>` XSS-escaped) and responsive CSS/JS. Contains **no SQL queries** and **no business logic**.
- **Service Layer (`com.quizplatform.service.*`)**: Reusable business logic shared by both Swing and Web (`AuthenticationServiceImpl`, `QuizServiceImpl`, `QuestionServiceImpl`, `QuizAttemptServiceImpl`, `PerformanceReportServiceImpl`, `UserServiceImpl`, `SystemSettingsServiceImpl`, `LeaderboardServiceImpl`, `MessageServiceImpl`, `NotificationServiceImpl`, `QuizReminderServiceImpl`).
- **Concurrency & Thread Isolation**: `SessionManager` supports `ThreadLocal` request-scoped user binding (`bindRequestUser` / `clearRequestUser` inside `AuthenticationFilter`), allowing concurrent web sessions to reuse service-layer authorization safely without affecting the single-user desktop session.
- **DAO Layer (`com.quizplatform.dao.impl.*`)**: Standard JDBC `PreparedStatement` queries and explicit `Connection` transactions (`setAutoCommit(false)`, `commit()`, `rollback()`).

---

## 3. Servlet Classes & URL Mappings

| Servlet / Filter | URL Mapping | `doGet()` Responsibilities | `doPost()` Responsibilities |
|---|---|---|---|
| `AuthenticationFilter` | `/*` | UTF-8 encoding, session validation, RBAC (`/admin/*`, `/creator/*`, `/participant/*`, `/quiz/*`), `SessionManager` `ThreadLocal` binding | Same + CSRF token validation on authenticated POST requests |
| `LoginServlet` | `""`, `/login` | Redirects authenticated users to role dashboard; renders `login.jsp` | Authenticates via `AuthenticationService`, rotates session (prevents session fixation), sets `authUser` & CSRF token, redirects by role |
| `RegisterServlet` | `/register` | Renders `register.jsp` | Validates fields, registers `PARTICIPANT` via `UserService.registerUser`, redirects to `/login` |
| `LogoutServlet` | `/logout`, `/dashboard` | `/dashboard` routes to role home; `/logout` invalidates `HttpSession` | Invalidates `HttpSession` and redirects to `/login?loggedOut=true` |
| `AdminDashboardServlet` | `/admin/dashboard` | Loads user counts, `PlatformPerformanceSummary`, pending quizzes, recent attempts | — |
| `AdminUserServlet` | `/admin/users` | Searches/filters users; loads edit form state | Creates, updates, activates/deactivates, or deletes users (with self-protection) |
| `AdminQuizServlet` | `/admin/quizzes` | Lists quizzes filtered by `QuizStatus` | Approves, rejects, or deletes quizzes (triggers creator notification) |
| `AdminSettingsServlet` | `/admin/settings` | Displays global limits and feature flags | Validates and persists settings via `SystemSettingsService` |
| `AdminAuditServlet` | `/admin/audit-logs` | Displays security audit KPIs and filterable audit/integrity log table | — |
| `CreatorDashboardServlet` | `/creator/dashboard` | Loads creator KPIs, authored quizzes, recent participant attempts | — |
| `CreatorQuizServlet` | `/creator/quizzes` | Lists creator quizzes; renders create/edit form (`action=new/edit`); renders per-quiz `QuestionAnalytics` (`action=analytics`) | Creates, updates, submits for approval, or deletes quizzes (ownership-checked) |
| `CreatorQuestionServlet` | `/creator/questions` | Displays quiz question bank and A–D option editor | Creates, updates, or deletes questions and 4 options (ownership-checked) |
| `ParticipantDashboardServlet` | `/participant/dashboard` | Loads approved quizzes, active resumable attempts, attempt limits, personal KPIs | — |
| `QuizWorkflowServlet` | `/quiz/instructions`, `/quiz/start`, `/quiz/take`, `/quiz/save-progress`, `/quiz/integrity-event`, `/quiz/submit`, `/quiz/result` | Instructions page; active exam page with server-calculated remaining time (auto-submits if expired); detailed attempt result & explanations | Starts/resumes `IN_PROGRESS` attempt; AJAX session auto-save; exam tab-switch integrity logging; synchronized transactional grading with duplicate-submission guard |
| `ParticipantHistoryServlet` | `/participant/history`, `/participant/export-csv` | Displays attempt history, quiz-by-quiz analytics, and downloads CSV report via `CsvReportExporter` | — |
| `LeaderboardServlet` | `/leaderboard` | Displays global rankings and per-quiz rankings via `LeaderboardService` | — |
| `MessagingServlet` | `/messages` | Loads role-based contacts, marks conversation read, displays messages | Validates and sends direct message via `MessageService` |
| `NotificationServlet` | `/notifications` | Lists user's in-app notifications | Marks one/all notifications read or deletes owned notification |
| `ReminderServlet` | `/participant/reminders` | Processes due reminders and lists participant reminders | Schedules future reminder or cancels pending reminder |

---

## 4. HTTP Request Processing, GET vs POST & Session Handling

### Request Lifecycle
1. Browser sends HTTP request to Apache Tomcat 10.1.
2. `AuthenticationFilter` intercepts `/*`, sets UTF-8 encoding and no-cache headers, and checks if the path is public (`/`, `/login`, `/register`, `/logout`, `/assets/*`).
3. For protected routes, `AuthenticationFilter` verifies `HttpSession.getAttribute("authUser")`, confirms the user is active in MySQL, validates `_csrf` / `X-CSRF-Token` on `POST`, enforces role-based URL access (`403` on mismatch), and binds the user to `SessionManager` for the request thread (`try/finally`).
4. Target Servlet executes `doGet()` or `doPost()`, delegates to the Service/DAO layer, and either:
   - **Forwards** (`RequestDispatcher.forward`) to a protected JSP under `/WEB-INF/views/...` (never directly URL-accessible), or
   - **Redirects** (`HttpServletResponse.sendRedirect`) after state-changing `POST` requests (**Post-Redirect-Get** pattern with session flash messages) to prevent browser refresh resubmission.

### GET vs POST Usage
- **`GET`** is strictly read-only and idempotent: rendering pages, searching/filtering users, viewing quiz instructions, loading active quiz questions, viewing results/analytics/leaderboards, and downloading CSV reports.
- **`POST`** is used for all state mutations: login, registration, logout, user/quiz/question/settings CRUD, starting a quiz attempt, AJAX answer auto-save, submitting a quiz, sending messages, and scheduling/cancelling reminders.

### Session & Authentication Security
- `LoginServlet` invalidates any prior `HttpSession` before creating a new session (prevents session fixation), sets a 30-minute timeout (`HttpOnly` cookie configured in `web.xml`), and clears the password from the `User` object stored in `HttpSession`.
- `LogoutServlet` calls `session.invalidate()` so back-button or subsequent protected requests redirect to `/login`.

---

## 5. Role-Based Access Control (RBAC)

- **`ADMIN`**: `/admin/dashboard`, `/admin/users`, `/admin/quizzes`, `/admin/settings`
- **`QUIZ_CREATOR`**: `/creator/dashboard`, `/creator/quizzes`, `/creator/questions`
- **`PARTICIPANT`**: `/participant/dashboard`, `/participant/history`, `/participant/export-csv`, `/participant/reminders`, `/quiz/*`
- **Shared Authenticated Routes**: `/dashboard`, `/leaderboard`, `/messages`, `/notifications`

Attempting to navigate directly to another role's URL returns **HTTP 403 Forbidden** rendered cleanly via `/WEB-INF/views/error/error.jsp` without exposing stack traces. Additionally, ownership checks in both Servlets and Services block cross-user tampering (e.g., Creator A editing Creator B's quiz, or Student B viewing Student A's attempt/result).

---

## 6. Database Schema & JDBC / DAO Architecture

Uses the existing `quiz_platform` MySQL 8.0 schema (10 core tables: `users`, `quizzes`, `questions`, `options`, `quiz_attempts`, `answers`, `messages`, `notifications`, `system_settings`, `quiz_reminders`, plus the additive `audit_logs` table for security & integrity telemetry) with **no destructive schema changes** and **no ORM**.
- All queries use `PreparedStatement` parameters to prevent SQL injection.
- Credentials live strictly in gitignored `src/main/resources/application.properties`.
- `QuizAttemptServiceImpl.submitAttempt()` executes grading and answer persistence inside a single JDBC transaction (`conn.setAutoCommit(false)`, `conn.commit()`, `conn.rollback()` on failure).

---

## 7. Quiz, Timer & Submission Workflow

```mermaid
sequenceDiagram
    participant S as Student Browser
    participant Q as QuizWorkflowServlet
    participant SVC as QuizAttemptServiceImpl
    participant DB as MySQL (quiz_attempts, answers)

    S->>Q: GET /quiz/instructions?quizId=1
    S->>Q: POST /quiz/start (CSRF verified)
    Q->>SVC: getActiveAttempt / startAttempt(quizId, userId)
    SVC->>DB: INSERT quiz_attempts (status='IN_PROGRESS', started_at=NOW())
    Q-->>S: 302 Redirect -> /quiz/take?attemptId=X
    S->>Q: GET /quiz/take?attemptId=X
    Q-->>S: Render questions (no isCorrect flags) + server remainingSeconds
    loop On option click
        S->>Q: POST /quiz/save-progress (AJAX)
        Q-->>S: Store selection in HttpSession + JSON {saved:true}
    end
    Note over S,Q: On manual submit OR countdown hitting 00:00
    S->>Q: POST /quiz/submit (attemptId, answers, timeExpired)
    Q->>SVC: submitAttempt() synchronized via AttemptSubmissionCoordinator
    SVC->>DB: BEGIN TX -> verify status==IN_PROGRESS -> check deadline -> grade options -> INSERT answers -> UPDATE quiz_attempts -> COMMIT
    Q-->>S: 302 Redirect -> /quiz/result?attemptId=X
```

- **Never trusts the browser**: Correct option flags are never sent to `/quiz/take`. Score, percentage, and deadline expiry (`started_at + duration_minutes`) are computed exclusively on the server.
- **Duplicate submission protection**: Protected at three levels — client button lock, Servlet pre-check on `AttemptStatus.IN_PROGRESS`, and `AttemptSubmissionCoordinator` synchronized lock + status validation inside `QuizAttemptServiceImpl`.

---

## 8. Innovation & Extra Effort Features

1. **Live Exam Countdown Timer + Auto-Save + Auto-Submit**: Real-time `MM:SS` timer synced to server remaining seconds, warning/danger visual states, session auto-save on option click, and automatic submission on `00:00`.
2. **Server-Side Deadline & Resumable Attempt Recovery**: Refreshing or reopening an in-progress quiz resumes with remaining server time; expired sessions auto-grade cleanly.
3. **Duplicate Submission Prevention**: Synchronized via `AttemptSubmissionCoordinator` with atomic JDBC transaction commit/rollback.
4. **Question-by-Question Creator Analytics**: Per-question accuracy bars, answered/correct/incorrect/unanswered counts (`CreatorQuizServlet?action=analytics`).
5. **Participant Performance Analytics & CSV Export**: Per-quiz summary breakdown + downloadable RFC 4180 CSV report (`CsvReportExporter`).
6. **Global & Per-Quiz Leaderboard**: Real-time ranked standings (`LeaderboardServlet`).
7. **Direct Messaging, Notifications & Scheduled Quiz Reminders**: Full web interfaces backed by existing services.
8. **CSRF Protection & Session Fixation Defense**: Per-session `SecureRandom` CSRF tokens and session rotation on login.
9. **Security Audit Trail & Exam Integrity Monitoring**: `audit_logs` MySQL table, `AuditService`, live tab-switch focus monitoring (`POST /quiz/integrity-event`), and Admin Audit Console (`/admin/audit-logs`).
10. **Smart Study Recommendations & Visual SVG/CSS Analytics**: `RecommendationService` personalized quiz/review/pacing suggestions, SVG donut result breakdown (`quiz-result.jsp`), accuracy trend bar chart (`history.jsp`), and Creator question difficulty classification (`EASY` / `MEDIUM` / `HARD` in `quiz-analytics.jsp`).

---

## 9. How to Run Both Applications

### Prerequisites
- Java 21+ (verified with JDK 26.0.2 compiling `--release 21`)
- MySQL 8.0 running with `quiz_platform` initialized (`database.sql`, `database_seed.sql`)
- `src/main/resources/application.properties` configured locally

### Run the Web Application (Embedded Apache Tomcat 10.1)
```powershell
mvn test-compile exec:java
```
Then open: `http://localhost:8080/login`

*(You can also deploy the generated `target/quizforge.war` to an external Apache Tomcat 10.1+ server.)*

### Run the Desktop Swing Application
```powershell
mvn test-compile
java -cp "target\classes;C:\Users\panda\.m2\repository\com\mysql\mysql-connector-j\8.3.0\mysql-connector-j-8.3.0.jar" com.quizplatform.Main
```

---

## 10. Evaluation Rubric Mapping (17 Marks)

| Rubric Category | Weight | Implemented Evidence in QuizForge |
|---|---:|---|
| **Servlet Implementation** | **10** | 14 `@WebServlet` controllers + `@WebFilter` (`AuthenticationFilter`) + `web.xml`; genuine `doGet()`/`doPost()` lifecycles; `HttpSession` login/logout & timeout; RBAC across Admin/Creator/Participant; PRG redirects & JSP forwarding; server-side validation, quiz execution, grading, and error handling. |
| **Code Quality & Execution** | **5** | Strict MVC separation (Servlet -> Service -> JDBC DAO -> Model -> JSTL/JSP views); `SessionManager` `ThreadLocal` request isolation + `WebAppUtils` shared helpers eliminating duplication; `PreparedStatement` + JDBC transactions; XSS escaping (`<c:out>` & `fn:escapeXml`); CSRF tokens; safe error pages without stack trace leaks; WAR packaging + 14 automated verification suites passing (incl. 38/38 Servlet integration checks). |
| **Innovation / Extra Effort** | **2** | Live countdown timer with session auto-save & expiry auto-submit; server-side deadline & resumable attempt recovery; synchronized duplicate submission prevention; **Security Audit & Exam Integrity Console** (`audit_logs` + tab-switch monitoring); **Smart Study Recommendations** (`RecommendationService`) & **visual SVG/CSS analytics charts** (donut breakdown, accuracy trend bars, question difficulty classification); CSV export, leaderboard, messaging, notifications, and reminders. |

---

## 11. Live University Demonstration Script

1. **Show Architecture & Code Separation**: Open `AuthenticationFilter.java`, `QuizWorkflowServlet.java`, `QuizAttemptServiceImpl.java`, and `quiz-take.jsp` (point out zero SQL/scriptlets in JSP and server-side grading).
2. **Demonstrate Security & RBAC**: Attempt `/admin/dashboard` logged out (redirects to `/login`); log in as `student1@quizplatform.com` / `student123` and try `/admin/dashboard` (returns `403 Forbidden`).
3. **Demonstrate Creator Workflow**: Log in as `creator1@quizplatform.com` / `creator123` -> create a quiz -> add questions -> submit for approval.
4. **Demonstrate Admin Governance**: Log in as `admin@quizplatform.com` / `admin123` -> approve the quiz on Admin Console -> inspect Users & System Settings.
5. **Demonstrate Participant Exam & Timer**: Log in as `student1@quizplatform.com` -> open Quiz Instructions -> start quiz -> navigate via Question Palette (note auto-save) -> submit -> review Question-by-Question explanations, History/Analytics, CSV export, and Leaderboard.
6. **Show Desktop Compatibility**: Launch `com.quizplatform.Main` to demonstrate both Web and Desktop share the exact same database and business layer.
