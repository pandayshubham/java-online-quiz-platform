# QuizForge — Java-Based Online Quiz Platform

## Overview

**QuizForge** is a dual-interface **Java Online Quiz Platform** built for university assessments, timed quizzes, and performance analytics. It provides:
- A **Jakarta Servlet 6.0 + JSP 3.1 + JSTL 3.0 Web Application** running on **Apache Tomcat 10.1**
- A preserved **Java Swing Desktop Application** (`com.quizplatform.Main`)

Both interfaces share the same **Service**, **JDBC DAO**, and **MySQL 8.0** backend.

---

## Problem Statement

Manual and disconnected quiz tools make exam administration slow and error-prone: students lack live timers and instant explanations, instructors lack question-level difficulty analytics, and unguarded web endpoints expose scores and role actions to tampering. QuizForge addresses these problems with a unified, role-restricted web and desktop platform featuring server-side grading, automated timers, audit logging, and actionable analytics.

---

## Objectives

1. Deliver a functional **Jakarta Servlet + JSP** web application structured around clean **MVC** separation.
2. Reuse existing business services and **JDBC DAO** classes across both Swing and Web without duplicating SQL or business rules.
3. Enforce strict **Authentication**, **Role-Based Access Control (RBAC)**, **CSRF**, **XSS**, and **PBKDF2** password security.
4. Provide practical enhancements including **Security Audit & Exam Integrity Monitoring**, **Smart Study Recommendations**, **Visual SVG/CSS Charts**, **Auto-Save**, **Timer Auto-Submit**, **Duplicate Submission Protection**, **Leaderboard**, and **CSV Export**.

---

## Features

- **Admin**: Platform KPI overview, User Management (create/edit/search/filter/activate/deactivate/delete), Quiz Governance (approve/reject/delete), System Settings, and Security Audit & Exam Integrity Console (`/admin/audit-logs`).
- **Quiz Creator**: Create/edit/delete quizzes, Question Bank editor (4 options A–D + explanation), Submit for Approval, and Question Difficulty & Accuracy Analytics (`EASY` / `MEDIUM` / `HARD`).
- **Participant**: Approved quiz catalog, Smart Study Recommendations, pre-quiz instructions, live countdown timer (`MM:SS`), question palette, AJAX session auto-save, resume interrupted attempts, auto-submit on expiry, duplicate submission guard, SVG outcome breakdown, attempt history, accuracy trend chart, CSV export, global/quiz leaderboard, reminders, notifications, and messaging.

---

## Technologies Used

- **Java 21** (`--release 21`) & **Apache Maven** (`war` packaging)
- **Jakarta Servlet API 6.0**, **JSP 3.1**, **JSTL 3.0**, **Apache Tomcat 10.1.34**
- **Java Swing** (Desktop UI)
- **JDBC** (`DriverManager`, `PreparedStatement`, explicit SQL transactions)
- **MySQL 8.0** & **MySQL Connector/J 8.3.0**
- **HTML5**, **CSS3**, **Vanilla JavaScript**

---

## Architecture & Roles

- **MVC Web Layer (`com.quizplatform.web.*` & `src/main/webapp/`)**:
  - `AuthenticationFilter` (`/*`): UTF-8 encoding, session auth, URL RBAC, CSRF validation, `SessionManager` `ThreadLocal` binding.
  - 14 `@WebServlet` controllers: `doGet()` / `doPost()`, validation, PRG redirects, and forwarding to protected `/WEB-INF/views/**` JSPs (0 scriptlets, 0 SQL).
- **Service Layer (`com.quizplatform.service.*`)**: Business logic, authorization, `AttemptSubmissionCoordinator` synchronization, `AuditService`, and `RecommendationService`.
- **DAO & Model Layer (`com.quizplatform.dao.*`, `com.quizplatform.model.*`)**: `PreparedStatement` CRUD and transactional grading.
- **Supported Roles**: `ADMIN`, `QUIZ_CREATOR`, `PARTICIPANT`.

---

## Database Overview

MySQL 8.0 database `quiz_platform` with 11 tables:
`users`, `quizzes`, `questions`, `options`, `quiz_attempts`, `answers`, `messages`, `notifications`, `system_settings`, `quiz_reminders`, and `audit_logs`.

---

## Security Features

- **Password Security**: `PasswordHashUtil` hashes newly registered, created, and updated user passwords via `UserService` using salted `PBKDF2WithHmacSHA256` (65,536 iterations, `SecureRandom` 16-byte salt), while preserving backward-compatible verification for legacy seeded academic accounts.
- **Role-Based Access Control (RBAC)**: Enforced at both `AuthenticationFilter` URL level and Service/Servlet ownership level.
- **CSRF & Session Security**: Session rotation on login, `HttpOnly` 30-minute session cookies, and `SecureRandom` `_csrf` tokens on authenticated POST forms and AJAX calls.
- **SQL Injection & XSS Prevention**: Parameterized `PreparedStatement` queries everywhere; `<c:out>` and `fn:escapeXml()` escaping across JSPs.
- **Server-Side Exam Integrity**: Correct answers (`isCorrect`) are omitted from `/quiz/take`; deadlines and scores are computed strictly on the server; tab switches are logged to `audit_logs`.

---

## Installation, Database Setup & Configuration

### Prerequisites
- Java 21+ JDK
- MySQL Server 8.0+ running locally
- Apache Maven (or IntelliJ IDEA bundled Maven)

### 1. Initialize Database Schema & Seed Data
```bat
mysql -u root -p < database.sql
mysql -u root -p < database_seed.sql
```

### 2. Configure Local Database Credentials
Copy `application.properties.example` to `src/main/resources/application.properties` and update your local MySQL credentials (this file is excluded by `.gitignore` — never commit real passwords):
```properties
db.url=jdbc:mysql://localhost:3306/quiz_platform?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
db.username=root
db.password=YOUR_MYSQL_PASSWORD
```

### Seeded Demo Accounts
- **Admin**: `admin@quizplatform.com` / `admin123`
- **Quiz Creator**: `creator1@quizplatform.com` / `creator123`
- **Participant**: `student1@quizplatform.com` / `student123`

---

## Windows CMD Execution Instructions

### Build & Generate WAR (`target\quizforge.war`)
```bat
cd C:\Users\panda\OneDrive\Desktop\Project
"C:\Program Files\JetBrains\IntelliJ IDEA 2025.2.3\plugins\maven\lib\maven3\bin\mvn.cmd" clean test-compile package
```

### Run the Web Application (Apache Tomcat 10.1)
```bat
cd C:\Users\panda\OneDrive\Desktop\Project
"C:\Program Files\JetBrains\IntelliJ IDEA 2025.2.3\plugins\maven\lib\maven3\bin\mvn.cmd" test-compile exec:java
```
Access URL: **`http://localhost:8080/login`**

### Run the Desktop Swing Application
```bat
cd C:\Users\panda\OneDrive\Desktop\Project
java -cp "target\classes;%USERPROFILE%\.m2\repository\com\mysql\mysql-connector-j\8.3.0\mysql-connector-j-8.3.0.jar" com.quizplatform.Main
```

---

## Test Execution Instructions

Run `DatabaseVerificationTest`, `RubricComplianceVerificationTest`, `ServletWebIntegrationTest`, or any of the 14 suites after `mvn test-compile`:
```bat
java -cp "target\classes;target\test-classes;<maven-classpath>" com.quizplatform.ServletWebIntegrationTest
java -cp "target\classes;target\test-classes;%USERPROFILE%\.m2\repository\com\mysql\mysql-connector-j\8.3.0\mysql-connector-j-8.3.0.jar" com.quizplatform.RubricComplianceVerificationTest
```

---

## Project Structure

```text
├── pom.xml                          Maven WAR & Tomcat 10.1 configuration
├── database.sql                     MySQL schema (11 tables)
├── database_seed.sql                Default settings, demo users, sample quizzes
├── application.properties.example   Template for local DB credentials
├── docs/
│   ├── FINAL_SUBMISSION_GUIDE.md    Complete evaluation & viva guide (22 sections)
│   └── WEB_ARCHITECTURE_AND_DEMO_GUIDE.md
└── src/
    ├── main/
    │   ├── java/com/quizplatform/
    │   │   ├── Main.java            Swing desktop entry point
    │   │   ├── config/              DatabaseConnection
    │   │   ├── dao/                 DAO interfaces & JDBC implementations
    │   │   ├── exception/           Custom exception hierarchy
    │   │   ├── model/               Entities & report DTOs
    │   │   ├── service/             Business logic, AuditService, RecommendationService
    │   │   ├── ui/                  Preserved Java Swing UI
    │   │   ├── util/                SessionManager, PasswordHashUtil, ValidationUtil, CSV
    │   │   └── web/                 WebServerLauncher, AuthenticationFilter, 14 Servlets
    │   └── webapp/
    │       ├── WEB-INF/web.xml      Session & 403/404/405/500 error-page config
    │       ├── WEB-INF/views/       Pure JSTL/JSP views
    │       └── assets/              styles.css & app.js
    └── test/java/com/quizplatform/  13 desktop/DB suites + ServletWebIntegrationTest
```

For full documentation, see [FINAL_SUBMISSION_GUIDE.md](docs/FINAL_SUBMISSION_GUIDE.md).
