package com.quizplatform;

import com.quizplatform.config.DatabaseConnection;
import com.quizplatform.model.AttemptStatus;
import com.quizplatform.model.Quiz;
import com.quizplatform.model.QuizAttempt;
import com.quizplatform.model.QuizStatus;
import com.quizplatform.service.QuizAttemptService;
import com.quizplatform.service.QuizService;
import com.quizplatform.service.impl.QuizAttemptServiceImpl;
import com.quizplatform.service.impl.QuizServiceImpl;
import com.quizplatform.web.WebServerLauncher;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * End-to-end HTTP integration test suite for the QuizForge Servlet Web Application.
 * Boots embedded Apache Tomcat 10.1 against the real MySQL database and exercises
 * authentication, session lifecycle, RBAC, CSRF, quiz creation, approval, taking,
 * server-side grading, duplicate submission prevention, timer expiry, CSV export, and logout.
 */
public class ServletWebIntegrationTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws Exception {
        System.out.println("================================================================================");
        System.out.println("  QUIZFORGE SERVLET WEB END-TO-END INTEGRATION TEST");
        System.out.println("================================================================================");

        WebServerLauncher server = new WebServerLauncher();
        int port = server.start(0); // Ephemeral free port
        String baseUrl = "http://localhost:" + port;
        System.out.println("Embedded Tomcat started at: " + baseUrl);

        Integer createdQuizId = null;
        Integer attemptId1 = null;
        Integer attemptId2 = null;
        String regEmail = "reg.test." + System.currentTimeMillis() + "@quizplatform.com";

        try {
            HttpClient anonClient = newClient();
            HttpClient adminClient = newClient();
            HttpClient creatorClient = newClient();
            HttpClient student1Client = newClient();
            HttpClient student2Client = newClient();

            // 1. Unauthenticated route protection
            HttpResponse<String> unauthResp = get(anonClient, baseUrl + "/admin/dashboard");
            check("1. Unauthenticated /admin/dashboard redirects to /login",
                    unauthResp.uri().getPath().endsWith("/login") && unauthResp.statusCode() == 200);

            // 2. Invalid login rejected
            HttpResponse<String> badLogin = postForm(anonClient, baseUrl + "/login", Map.of(
                    "email", "admin@quizplatform.com",
                    "password", "wrongpassword"
            ));
            check("2. Invalid login returns 401 and stays on login page",
                    badLogin.statusCode() == 401 && badLogin.body().contains("Invalid email or password"));

            // 3. Valid logins for all 3 roles
            HttpResponse<String> adminDash = login(adminClient, baseUrl, "admin@quizplatform.com", "admin123");
            check("3a. Admin login lands on /admin/dashboard with 200 OK",
                    adminDash.statusCode() == 200 && adminDash.uri().getPath().endsWith("/admin/dashboard")
                            && adminDash.body().contains("Administrator Console"));

            HttpResponse<String> creatorDash = login(creatorClient, baseUrl, "creator1@quizplatform.com", "creator123");
            check("3b. Creator login lands on /creator/dashboard with 200 OK",
                    creatorDash.statusCode() == 200 && creatorDash.uri().getPath().endsWith("/creator/dashboard")
                            && creatorDash.body().contains("Quiz Creator Workspace"));

            HttpResponse<String> studentDash = login(student1Client, baseUrl, "student1@quizplatform.com", "student123");
            check("3c. Participant login lands on /participant/dashboard with 200 OK",
                    studentDash.statusCode() == 200 && studentDash.uri().getPath().endsWith("/participant/dashboard")
                            && studentDash.body().contains("Student Quiz Portal"));

            login(student2Client, baseUrl, "student2@quizplatform.com", "student123");

            // 4. Role-Based Access Control (RBAC)
            check("4a. Participant blocked from /admin/dashboard (403)",
                    get(student1Client, baseUrl + "/admin/dashboard").statusCode() == 403);
            check("4b. Participant blocked from /creator/quizzes (403)",
                    get(student1Client, baseUrl + "/creator/quizzes").statusCode() == 403);
            check("4c. Creator blocked from /admin/users (403)",
                    get(creatorClient, baseUrl + "/admin/users").statusCode() == 403);
            check("4d. Admin blocked from /participant/dashboard (403)",
                    get(adminClient, baseUrl + "/participant/dashboard").statusCode() == 403);

            // 5. CSRF protection on authenticated POST
            HttpResponse<String> missingCsrf = postForm(adminClient, baseUrl + "/admin/settings", Map.of(
                    "default_quiz_duration", "15"
            ));
            check("5. Authenticated POST without CSRF token returns 403", missingCsrf.statusCode() == 403);

            // 6. Creator creates quiz, adds 2 questions, submits for approval
            String creatorCsrf = extractCsrf(creatorDash.body());
            String uniqueTitle = "Servlet Integration Quiz " + System.currentTimeMillis();
            HttpResponse<String> createQuizResp = postForm(creatorClient, baseUrl + "/creator/quizzes", Map.of(
                    "_csrf", creatorCsrf,
                    "action", "create",
                    "title", uniqueTitle,
                    "description", "Automated Servlet test quiz",
                    "durationMinutes", "10"
            ));
            check("6a. Creator create quiz redirects to /creator/questions",
                    createQuizResp.statusCode() == 200 && createQuizResp.uri().getPath().endsWith("/creator/questions"));

            QuizService quizService = new QuizServiceImpl();
            List<Quiz> creatorQuizzes = quizService.getQuizzesByCreator(2);
            Quiz createdQuiz = creatorQuizzes.stream()
                    .filter(q -> uniqueTitle.equals(q.getTitle()))
                    .findFirst().orElse(null);
            check("6b. Created quiz persisted in MySQL as DRAFT",
                    createdQuiz != null && createdQuiz.getStatus() == QuizStatus.DRAFT);
            createdQuizId = createdQuiz != null ? createdQuiz.getId() : null;

            String qCsrf = extractCsrf(createQuizResp.body());
            postForm(creatorClient, baseUrl + "/creator/questions", Map.of(
                    "_csrf", qCsrf,
                    "quizId", String.valueOf(createdQuizId),
                    "action", "create",
                    "questionText", "Which interface handles HTTP requests in Jakarta Servlet?",
                    "optionA", "HttpServlet",
                    "optionB", "Runnable",
                    "optionC", "Comparable",
                    "optionD", "AutoCloseable",
                    "correctOption", "A",
                    "explanation", "HttpServlet extends GenericServlet for HTTP."
            ));
            postForm(creatorClient, baseUrl + "/creator/questions", Map.of(
                    "_csrf", qCsrf,
                    "quizId", String.valueOf(createdQuizId),
                    "action", "create",
                    "questionText", "Which HTTP method should mutate server state?",
                    "optionA", "HEAD",
                    "optionB", "POST",
                    "optionC", "OPTIONS",
                    "optionD", "TRACE",
                    "correctOption", "B",
                    "explanation", "POST is used for state-changing operations."
            ));
            check("6c. Both questions saved for quiz",
                    quizService.getQuestionCountByQuizId(createdQuizId) == 2);

            postForm(creatorClient, baseUrl + "/creator/quizzes", Map.of(
                    "_csrf", qCsrf,
                    "action", "submit",
                    "quizId", String.valueOf(createdQuizId)
            ));
            check("6d. Quiz status transitioned to PENDING_APPROVAL",
                    quizService.getQuizById(createdQuizId).getStatus() == QuizStatus.PENDING_APPROVAL);

            // 7. Admin approves quiz
            HttpResponse<String> adminQuizzes = get(adminClient, baseUrl + "/admin/quizzes");
            String adminCsrf = extractCsrf(adminQuizzes.body());
            postForm(adminClient, baseUrl + "/admin/quizzes", Map.of(
                    "_csrf", adminCsrf,
                    "quizId", String.valueOf(createdQuizId),
                    "action", "approve"
            ));
            check("7. Admin approved quiz (status = APPROVED)",
                    quizService.getQuizById(createdQuizId).getStatus() == QuizStatus.APPROVED);

            // 8. Participant views instructions, starts quiz, saves progress, submits answers
            HttpResponse<String> instrResp = get(student1Client, baseUrl + "/quiz/instructions?quizId=" + createdQuizId);
            check("8a. Participant can view quiz instructions",
                    instrResp.statusCode() == 200 && instrResp.body().contains(uniqueTitle));

            String pCsrf = extractCsrf(instrResp.body());
            HttpResponse<String> takeResp = postForm(student1Client, baseUrl + "/quiz/start", Map.of(
                    "_csrf", pCsrf,
                    "quizId", String.valueOf(createdQuizId)
            ));
            check("8b. Starting quiz redirects to /quiz/take and hides correct answer flags",
                    takeResp.statusCode() == 200
                            && takeResp.uri().getPath().endsWith("/quiz/take")
                            && takeResp.body().contains("Which interface handles HTTP requests")
                            && !takeResp.body().contains("isCorrect"));

            QuizAttemptService attemptService = new QuizAttemptServiceImpl();
            List<QuizAttempt> s1Attempts = attemptService.getAttemptsByParticipantAndQuiz(4, createdQuizId);
            attemptId1 = s1Attempts.get(0).getId();

            // Extract question & option IDs from rendered form
            List<String[]> inputs = extractRadioInputs(takeResp.body());
            // Q1: choose Option A (correct), Q2: choose Option A (incorrect)
            String q1Name = inputs.get(0)[0];
            String q1OptA = inputs.get(0)[1];
            String q2Name = inputs.get(4)[0];
            String q2OptA = inputs.get(4)[1];

            HttpResponse<String> saveProgress = postForm(student1Client, baseUrl + "/quiz/save-progress", Map.of(
                    "_csrf", extractCsrf(takeResp.body()),
                    "attemptId", String.valueOf(attemptId1),
                    "questionId", q1Name.replace("q_", ""),
                    "optionId", q1OptA
            ));
            check("8c. AJAX /quiz/save-progress persists answer in session",
                    saveProgress.statusCode() == 200 && saveProgress.body().contains("\"saved\":true"));

            HttpResponse<String> integrityEvent = postForm(student1Client, baseUrl + "/quiz/integrity-event", Map.of(
                    "_csrf", extractCsrf(takeResp.body()),
                    "attemptId", String.valueOf(attemptId1),
                    "eventType", "TAB_SWITCH"
            ));
            check("8c-2. Exam integrity monitor logs tab switch warning to audit trail",
                    integrityEvent.statusCode() == 200 && integrityEvent.body().contains("\"warningCount\":1"));

            HttpResponse<String> submitResp = postForm(student1Client, baseUrl + "/quiz/submit", Map.of(
                    "_csrf", extractCsrf(takeResp.body()),
                    "attemptId", String.valueOf(attemptId1),
                    "timeExpired", "false",
                    q1Name, q1OptA,
                    q2Name, q2OptA
            ));
            QuizAttempt graded1 = attemptService.getAttemptById(attemptId1);
            check("8d. Server-side grading evaluates 1/2 (50.0%) and COMPLETED with SVG chart",
                    submitResp.statusCode() == 200
                            && submitResp.uri().getPath().endsWith("/quiz/result")
                            && submitResp.body().contains("Visual Outcome Breakdown")
                            && graded1.getStatus() == AttemptStatus.COMPLETED
                            && graded1.getScore() == 1
                            && Double.compare(graded1.getPercentage(), 50.0) == 0);

            // 9. Duplicate submission prevention
            HttpResponse<String> dupSubmit = postForm(student1Client, baseUrl + "/quiz/submit", Map.of(
                    "_csrf", extractCsrf(submitResp.body()),
                    "attemptId", String.valueOf(attemptId1),
                    "timeExpired", "false",
                    q1Name, q1OptA
            ));
            check("9. Duplicate submission is blocked and preserves original score",
                    dupSubmit.uri().getPath().endsWith("/quiz/result")
                            && dupSubmit.body().contains("Duplicate submission prevented")
                            && attemptService.getAttemptById(attemptId1).getScore() == 1);

            // 10. Cross-user unauthorized attempt access blocked
            HttpResponse<String> otherStudentResult = get(student2Client, baseUrl + "/quiz/result?attemptId=" + attemptId1);
            check("10. Another participant cannot view student1's attempt result (403)",
                    otherStudentResult.statusCode() == 403);

            // 11. Server-side timer expiry auto-submit
            HttpResponse<String> start2 = postForm(student1Client, baseUrl + "/quiz/start", Map.of(
                    "_csrf", extractCsrf(submitResp.body()),
                    "quizId", String.valueOf(createdQuizId)
            ));
            attemptId2 = attemptService.getAttemptsByParticipantAndQuiz(4, createdQuizId).get(0).getId();
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement("UPDATE quiz_attempts SET started_at = ? WHERE id = ?")) {
                ps.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now().minusMinutes(25)));
                ps.setInt(2, attemptId2);
                ps.executeUpdate();
            }
            HttpResponse<String> expiredTake = get(student1Client, baseUrl + "/quiz/take?attemptId=" + attemptId2);
            QuizAttempt graded2 = attemptService.getAttemptById(attemptId2);
            check("11. Expired attempt auto-submits on server as TIME_EXPIRED",
                    expiredTake.uri().getPath().endsWith("/quiz/result")
                            && graded2.getStatus() == AttemptStatus.TIME_EXPIRED);

            // 12. History, CSV Export, Leaderboard, Creator Analytics, Logout
            HttpResponse<String> histResp = get(student1Client, baseUrl + "/participant/history");
            check("12a. Participant history & analytics page loads",
                    histResp.statusCode() == 200 && histResp.body().contains(uniqueTitle));

            HttpResponse<String> csvResp = get(student1Client, baseUrl + "/participant/export-csv");
            check("12b. CSV export downloads valid CSV report",
                    csvResp.statusCode() == 200
                            && csvResp.headers().firstValue("Content-Type").orElse("").contains("text/csv")
                            && csvResp.body().contains(uniqueTitle));

            HttpResponse<String> lbResp = get(student1Client, baseUrl + "/leaderboard?quizId=" + createdQuizId);
            check("12c. Leaderboard displays real DB rankings",
                    lbResp.statusCode() == 200 && lbResp.body().contains("Charlie Brown"));

            HttpResponse<String> creatorAnalytics = get(creatorClient, baseUrl + "/creator/quizzes?action=analytics&id=" + createdQuizId);
            check("12d. Creator analytics displays question difficulty & accuracy breakdown",
                    creatorAnalytics.statusCode() == 200
                            && creatorAnalytics.body().contains("Question Difficulty")
                            && (creatorAnalytics.body().contains("EASY") || creatorAnalytics.body().contains("HARD")));

            // 13. Secondary pages, audit console, recommendations, security guards, static assets, and 404
            check("13a. Static CSS & JS served with 200 OK",
                    get(anonClient, baseUrl + "/assets/css/styles.css").statusCode() == 200
                            && get(anonClient, baseUrl + "/assets/js/app.js").statusCode() == 200);
            check("13b. Register page renders cleanly (200 OK)",
                    get(anonClient, baseUrl + "/register").statusCode() == 200);
            HttpClient regClient = newClient();
            HttpResponse<String> regSubmit = postForm(regClient, baseUrl + "/register", Map.of(
                    "name", "Hashed Test Student",
                    "email", regEmail,
                    "password", "StrongPass123",
                    "confirmPassword", "StrongPass123"
            ));
            com.quizplatform.model.User storedRegUser = new com.quizplatform.dao.impl.UserDAOImpl().findByEmail(regEmail);
            HttpResponse<String> regLogin = login(regClient, baseUrl, regEmail, "StrongPass123");
            check("13b-2. Registered user password stored as PBKDF2 hash and login succeeds",
                    regSubmit.uri().getPath().endsWith("/login")
                            && storedRegUser != null
                            && storedRegUser.getPassword() != null
                            && storedRegUser.getPassword().startsWith("pbkdf2$")
                            && regLogin.uri().getPath().endsWith("/participant/dashboard"));
            check("13c. Admin users, settings, and audit-logs console render cleanly",
                    get(adminClient, baseUrl + "/admin/users").statusCode() == 200
                            && get(adminClient, baseUrl + "/admin/settings").statusCode() == 200
                            && get(adminClient, baseUrl + "/admin/audit-logs?severity=ALERT").statusCode() == 200);
            HttpResponse<String> auditLogsResp = get(adminClient, baseUrl + "/admin/audit-logs?severity=ALERT");
            check("13c-2. Audit console records TAB_SWITCH_WARNING, DUPLICATE_SUBMIT_BLOCKED, and UNAUTHORIZED_ACCESS_BLOCKED",
                    auditLogsResp.body().contains("TAB_SWITCH_WARNING")
                            && auditLogsResp.body().contains("DUPLICATE_SUBMIT_BLOCKED")
                            && auditLogsResp.body().contains("UNAUTHORIZED_ACCESS_BLOCKED"));
            check("13d. Creator new quiz form renders cleanly",
                    get(creatorClient, baseUrl + "/creator/quizzes?action=new").statusCode() == 200);
            check("13e. Messages, notifications, and reminders render cleanly",
                    get(student1Client, baseUrl + "/messages").statusCode() == 200
                            && get(student1Client, baseUrl + "/notifications").statusCode() == 200
                            && get(student1Client, baseUrl + "/participant/reminders").statusCode() == 200);
            HttpResponse<String> s1DashAfter = get(student1Client, baseUrl + "/participant/dashboard");
            check("13e-2. Participant dashboard displays Smart Study Recommendations",
                    s1DashAfter.statusCode() == 200 && s1DashAfter.body().contains("Smart Study Recommendations"));
            HttpResponse<String> crossMsg = postForm(student1Client, baseUrl + "/messages", Map.of(
                    "_csrf", extractCsrf(s1DashAfter.body()),
                    "receiverId", "5", // student2 (another PARTICIPANT)
                    "messageText", "Should be blocked"
            ));
            check("13e-3. Participant cannot send direct message to another participant",
                    crossMsg.body().contains("You cannot message this user"));
            HttpResponse<String> delAttemptedQuiz = postForm(creatorClient, baseUrl + "/creator/quizzes", Map.of(
                    "_csrf", extractCsrf(creatorAnalytics.body()),
                    "action", "delete",
                    "quizId", String.valueOf(createdQuizId)
            ));
            check("13e-4. Creator deleting quiz with existing attempts shows friendly validation error",
                    delAttemptedQuiz.body().contains("participant attempts already exist"));
            check("13f. Unknown route returns clean 404 error page without stack trace",
                    get(student1Client, baseUrl + "/does-not-exist").statusCode() == 404
                            && !get(student1Client, baseUrl + "/does-not-exist").body().contains("Exception"));

            HttpResponse<String> logoutResp = postForm(student1Client, baseUrl + "/logout", Map.of(
                    "_csrf", extractCsrf(histResp.body())
            ));
            HttpResponse<String> postLogout = get(student1Client, baseUrl + "/participant/dashboard");
            check("12e. Logout invalidates session and blocks protected routes",
                    logoutResp.uri().getPath().endsWith("/login")
                            && postLogout.uri().getPath().endsWith("/login"));

        } finally {
            cleanupTestData(createdQuizId, attemptId1, attemptId2, regEmail);
            server.stop();
        }

        System.out.println("================================================================================");
        System.out.println("SERVLET INTEGRATION SUMMARY: Passed=" + passed + ", Failed=" + failed);
        System.out.println("================================================================================");
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static HttpClient newClient() {
        CookieManager cm = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
        return HttpClient.newBuilder()
                .cookieHandler(cm)
                .followRedirects(HttpClient.Redirect.ALWAYS)
                .build();
    }

    private static HttpResponse<String> login(HttpClient client, String baseUrl, String email, String password)
            throws Exception {
        return postForm(client, baseUrl + "/login", Map.of("email", email, "password", password));
    }

    private static HttpResponse<String> get(HttpClient client, String url) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create(url)).GET().build();
        return client.send(req, HttpResponse.BodyHandlers.ofString());
    }

    private static HttpResponse<String> postForm(HttpClient client, String url, Map<String, String> params)
            throws Exception {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : params.entrySet()) {
            if (sb.length() > 0) sb.append("&");
            sb.append(URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8));
            sb.append("=");
            sb.append(URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8));
        }
        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(sb.toString()))
                .build();
        return client.send(req, HttpResponse.BodyHandlers.ofString());
    }

    private static String extractCsrf(String html) {
        Matcher m = Pattern.compile("name=\"_csrf\"\\s+value=\"([^\"]+)\"").matcher(html);
        if (m.find()) {
            return m.group(1);
        }
        Matcher m2 = Pattern.compile("data-csrf=\"([^\"]+)\"").matcher(html);
        return m2.find() ? m2.group(1) : "";
    }

    private static List<String[]> extractRadioInputs(String html) {
        java.util.ArrayList<String[]> list = new java.util.ArrayList<>();
        Matcher m = Pattern.compile("name=\"(q_\\d+)\"\\s+value=\"(\\d+)\"").matcher(html);
        while (m.find()) {
            list.add(new String[]{m.group(1), m.group(2)});
        }
        return list;
    }

    private static void cleanupTestData(Integer quizId, Integer attempt1, Integer attempt2, String regEmail) {
        try (Connection conn = DatabaseConnection.getConnection()) {
            for (Integer aid : new Integer[]{attempt1, attempt2}) {
                if (aid != null) {
                    try (PreparedStatement ps = conn.prepareStatement("DELETE FROM answers WHERE attempt_id = ?")) {
                        ps.setInt(1, aid);
                        ps.executeUpdate();
                    }
                    try (PreparedStatement ps = conn.prepareStatement("DELETE FROM quiz_attempts WHERE id = ?")) {
                        ps.setInt(1, aid);
                        ps.executeUpdate();
                    }
                }
            }
            if (quizId != null) {
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM quizzes WHERE id = ?")) {
                    ps.setInt(1, quizId);
                    ps.executeUpdate();
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "DELETE FROM notifications WHERE title LIKE '%Servlet Integration Quiz%'")) {
                ps.executeUpdate();
            }
            for (Integer aid : new Integer[]{attempt1, attempt2}) {
                if (aid != null) {
                    try (PreparedStatement ps = conn.prepareStatement("DELETE FROM audit_logs WHERE target_entity = ?")) {
                        ps.setString(1, "Attempt #" + aid);
                        ps.executeUpdate();
                    }
                }
            }
            if (quizId != null) {
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM audit_logs WHERE target_entity = ?")) {
                    ps.setString(1, "Quiz #" + quizId);
                    ps.executeUpdate();
                }
            }
            if (regEmail != null) {
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM audit_logs WHERE user_email = ?")) {
                    ps.setString(1, regEmail);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM users WHERE email = ?")) {
                    ps.setString(1, regEmail);
                    ps.executeUpdate();
                }
            }
        } catch (Exception ex) {
            System.err.println("Cleanup warning: " + ex.getMessage());
        }
    }

    private static void check(String label, boolean cond) {
        if (cond) {
            System.out.println("  [PASS] " + label);
            passed++;
        } else {
            System.err.println("  [FAIL] " + label);
            failed++;
        }
    }
}
