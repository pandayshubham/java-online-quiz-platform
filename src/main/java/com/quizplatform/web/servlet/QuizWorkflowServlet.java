package com.quizplatform.web.servlet;

import com.quizplatform.exception.ValidationException;
import com.quizplatform.model.AttemptStatus;
import com.quizplatform.model.Option;
import com.quizplatform.model.Question;
import com.quizplatform.model.Quiz;
import com.quizplatform.model.QuizAttempt;
import com.quizplatform.model.QuizStatus;
import com.quizplatform.model.User;
import com.quizplatform.model.report.AttemptPerformanceDetail;
import com.quizplatform.web.util.ServiceRegistry;
import com.quizplatform.web.util.WebAppUtils;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * End-to-end quiz execution workflow controller:
 * - GET  /quiz/instructions : shows quiz rules, remaining attempts, and start/resume action
 * - POST /quiz/start        : creates or resumes an IN_PROGRESS attempt
 * - GET  /quiz/take         : serves active quiz questions with server-computed remaining time
 * - POST /quiz/save-progress: saves in-progress selections in HttpSession (AJAX)
 * - POST /quiz/submit       : server-side synchronized, transactional grading & duplicate protection
 * - GET  /quiz/result       : displays graded attempt breakdown & explanations
 */
@WebServlet(
        name = "QuizWorkflowServlet",
        urlPatterns = {"/quiz/instructions", "/quiz/start", "/quiz/take", "/quiz/save-progress", "/quiz/integrity-event", "/quiz/submit", "/quiz/result"}
)
public class QuizWorkflowServlet extends HttpServlet {

    private static final String SESSION_ANSWERS_PREFIX = "attemptAnswers_";
    private static final String SESSION_WARNINGS_PREFIX = "attemptWarnings_";

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String path = req.getServletPath();
        User participant = WebAppUtils.getAuthenticatedUser(req);

        switch (path) {
            case "/quiz/instructions" -> handleInstructions(req, resp, participant);
            case "/quiz/take" -> handleTakeQuiz(req, resp, participant);
            case "/quiz/result" -> handleResult(req, resp, participant);
            default -> resp.sendRedirect(req.getContextPath() + "/participant/dashboard");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String path = req.getServletPath();
        User participant = WebAppUtils.getAuthenticatedUser(req);

        switch (path) {
            case "/quiz/start" -> handleStartAttempt(req, resp, participant);
            case "/quiz/save-progress" -> handleSaveProgress(req, resp, participant);
            case "/quiz/integrity-event" -> handleIntegrityEvent(req, resp, participant);
            case "/quiz/submit" -> handleSubmitAttempt(req, resp, participant);
            default -> resp.sendRedirect(req.getContextPath() + "/participant/dashboard");
        }
    }

    private void handleInstructions(HttpServletRequest req, HttpServletResponse resp, User participant)
            throws ServletException, IOException {
        int quizId = WebAppUtils.parsePositiveInt(req.getParameter("quizId"), 0);
        Quiz quiz = ServiceRegistry.quizService().getQuizById(quizId);
        if (quiz == null || quiz.getStatus() != QuizStatus.APPROVED) {
            WebAppUtils.setFlashError(req, "The requested quiz is unavailable or not approved.");
            resp.sendRedirect(req.getContextPath() + "/participant/dashboard");
            return;
        }

        int questionCount = ServiceRegistry.quizService().getQuestionCountByQuizId(quizId);
        int maxAttempts = ServiceRegistry.settingsService().getIntSetting("maximum_attempts", 3);
        boolean attemptsEnabled = ServiceRegistry.settingsService().isQuizAttemptsEnabled();
        QuizAttempt activeAttempt = ServiceRegistry.attemptService().getActiveAttempt(quizId, participant.getId());

        int finishedAttempts = countFinishedAttempts(participant.getId(), quizId);
        User creator = ServiceRegistry.userService().getUserById(quiz.getCreatorId());

        req.setAttribute("quiz", quiz);
        req.setAttribute("creatorName", creator != null ? creator.getName() : "Instructor");
        req.setAttribute("questionCount", questionCount);
        req.setAttribute("activeAttempt", activeAttempt);
        req.setAttribute("finishedAttempts", finishedAttempts);
        req.setAttribute("maxAttempts", maxAttempts);
        req.setAttribute("attemptsEnabled", attemptsEnabled);
        req.setAttribute("canStart", attemptsEnabled && questionCount > 0 && (activeAttempt != null || finishedAttempts < maxAttempts));

        WebAppUtils.forward(req, resp, "/WEB-INF/views/participant/quiz-instructions.jsp");
    }

    private void handleStartAttempt(HttpServletRequest req, HttpServletResponse resp, User participant)
            throws IOException {
        int quizId = WebAppUtils.parsePositiveInt(req.getParameter("quizId"), 0);
        var attemptService = ServiceRegistry.attemptService();
        var quizService = ServiceRegistry.quizService();

        try {
            Quiz quiz = quizService.getQuizById(quizId);
            if (quiz == null || quiz.getStatus() != QuizStatus.APPROVED) {
                throw new ValidationException("Selected quiz is not available for attempts.");
            }
            if (quizService.getQuestionCountByQuizId(quizId) == 0) {
                throw new ValidationException("This quiz currently has no questions.");
            }

            // Resume existing active attempt instead of creating duplicate IN_PROGRESS records
            QuizAttempt active = attemptService.getActiveAttempt(quizId, participant.getId());
            if (active != null) {
                resp.sendRedirect(req.getContextPath() + "/quiz/take?attemptId=" + active.getId());
                return;
            }

            int maxAttempts = ServiceRegistry.settingsService().getIntSetting("maximum_attempts", 3);
            int finishedAttempts = countFinishedAttempts(participant.getId(), quizId);
            if (finishedAttempts >= maxAttempts) {
                throw new ValidationException("Maximum attempt limit (" + maxAttempts + ") reached for this quiz.");
            }

            int attemptId = attemptService.startAttempt(quizId, participant.getId());
            ServiceRegistry.auditService().recordEvent(participant, null, null, "ATTEMPT_STARTED",
                    "Attempt #" + attemptId, "Started quiz '" + quiz.getTitle() + "' (Quiz #" + quizId + ")",
                    WebAppUtils.getClientIp(req), "INFO");
            resp.sendRedirect(req.getContextPath() + "/quiz/take?attemptId=" + attemptId);
        } catch (Exception ex) {
            WebAppUtils.setFlashError(req, WebAppUtils.toSafeErrorMessage(ex));
            resp.sendRedirect(req.getContextPath() + "/participant/dashboard");
        }
    }

    private void handleTakeQuiz(HttpServletRequest req, HttpServletResponse resp, User participant)
            throws ServletException, IOException {
        int attemptId = WebAppUtils.parsePositiveInt(req.getParameter("attemptId"), 0);
        QuizAttempt attempt;
        try {
            attempt = ServiceRegistry.attemptService().getAttemptById(attemptId);
        } catch (SecurityException se) {
            WebAppUtils.sendErrorPage(req, resp, HttpServletResponse.SC_FORBIDDEN, "Access Denied", se.getMessage());
            return;
        }

        if (attempt == null) {
            WebAppUtils.setFlashError(req, "Quiz attempt not found.");
            resp.sendRedirect(req.getContextPath() + "/participant/dashboard");
            return;
        }

        if (attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
            resp.sendRedirect(req.getContextPath() + "/quiz/result?attemptId=" + attemptId);
            return;
        }

        Quiz quiz = ServiceRegistry.quizService().getQuizById(attempt.getQuizId());
        if (quiz == null) {
            WebAppUtils.setFlashError(req, "Associated quiz could not be found.");
            resp.sendRedirect(req.getContextPath() + "/participant/dashboard");
            return;
        }

        long remainingSeconds = calculateRemainingSeconds(attempt, quiz);
        HttpSession session = req.getSession(true);
        Map<Integer, Integer> savedAnswers = getOrCreateSessionAnswerMap(session, attemptId);

        // If timer already expired on server, auto-submit immediately
        if (remainingSeconds <= 0) {
            try {
                ServiceRegistry.attemptService().submitAttempt(attemptId, savedAnswers, true);
                session.removeAttribute(SESSION_ANSWERS_PREFIX + attemptId);
                WebAppUtils.setFlashError(req, "Quiz time expired. Your saved answers were automatically submitted.");
            } catch (Exception ignored) {
            }
            resp.sendRedirect(req.getContextPath() + "/quiz/result?attemptId=" + attemptId);
            return;
        }

        var questionService = ServiceRegistry.questionService();
        List<Question> questions = questionService.getQuestionsByQuizId(quiz.getId());
        Map<Integer, List<Option>> optionsMap = new LinkedHashMap<>();
        for (Question q : questions) {
            optionsMap.put(q.getId(), questionService.getOptionsByQuestionId(q.getId()));
        }

        req.setAttribute("quiz", quiz);
        req.setAttribute("attempt", attempt);
        req.setAttribute("questions", questions);
        req.setAttribute("optionsMap", optionsMap);
        req.setAttribute("savedAnswers", savedAnswers);
        req.setAttribute("remainingSeconds", remainingSeconds);
        Object warnCount = session.getAttribute(SESSION_WARNINGS_PREFIX + attemptId);
        req.setAttribute("integrityWarnings", warnCount instanceof Integer c ? c : 0);

        WebAppUtils.forward(req, resp, "/WEB-INF/views/participant/quiz-take.jsp");
    }

    private void handleIntegrityEvent(HttpServletRequest req, HttpServletResponse resp, User participant)
            throws IOException {
        resp.setContentType("application/json; charset=UTF-8");
        int attemptId = WebAppUtils.parsePositiveInt(req.getParameter("attemptId"), 0);
        String eventType = req.getParameter("eventType");
        if (eventType == null || eventType.isBlank()) {
            eventType = "TAB_SWITCH";
        }

        try {
            QuizAttempt attempt = ServiceRegistry.attemptService().getAttemptById(attemptId);
            if (attempt == null || attempt.getParticipantId() != participant.getId()
                    || attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.getWriter().write("{\"logged\":false}");
                return;
            }
            HttpSession session = req.getSession(true);
            String warnKey = SESSION_WARNINGS_PREFIX + attemptId;
            int currentCount = session.getAttribute(warnKey) instanceof Integer c ? c : 0;
            int updatedCount = currentCount + 1;
            session.setAttribute(warnKey, updatedCount);

            ServiceRegistry.auditService().recordEvent(
                    participant, null, null,
                    "TAB_SWITCH_WARNING",
                    "Attempt #" + attemptId,
                    "Exam integrity signal (" + eventType.trim() + ") recorded during active attempt (count=" + updatedCount + ")",
                    WebAppUtils.getClientIp(req),
                    "ALERT");

            resp.getWriter().write("{\"logged\":true,\"warningCount\":" + updatedCount + "}");
        } catch (SecurityException se) {
            resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
            resp.getWriter().write("{\"logged\":false}");
        }
    }

    private void handleSaveProgress(HttpServletRequest req, HttpServletResponse resp, User participant)
            throws IOException {
        resp.setContentType("application/json; charset=UTF-8");
        int attemptId = WebAppUtils.parsePositiveInt(req.getParameter("attemptId"), 0);
        int questionId = WebAppUtils.parsePositiveInt(req.getParameter("questionId"), 0);
        int optionId = WebAppUtils.parsePositiveInt(req.getParameter("optionId"), 0);

        try {
            QuizAttempt attempt = ServiceRegistry.attemptService().getAttemptById(attemptId);
            if (attempt == null || attempt.getParticipantId() != participant.getId()
                    || attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.getWriter().write("{\"saved\":false}");
                return;
            }
            if (!isOptionValidForQuestion(attempt.getQuizId(), questionId, optionId)) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.getWriter().write("{\"saved\":false}");
                return;
            }

            Map<Integer, Integer> savedAnswers = getOrCreateSessionAnswerMap(req.getSession(true), attemptId);
            savedAnswers.put(questionId, optionId);
            resp.getWriter().write("{\"saved\":true,\"answeredCount\":" + savedAnswers.size() + "}");
        } catch (SecurityException se) {
            resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
            resp.getWriter().write("{\"saved\":false}");
        }
    }

    private void handleSubmitAttempt(HttpServletRequest req, HttpServletResponse resp, User participant)
            throws ServletException, IOException {
        int attemptId = WebAppUtils.parsePositiveInt(req.getParameter("attemptId"), 0);
        boolean clientExpired = "true".equalsIgnoreCase(req.getParameter("timeExpired"));

        var attemptService = ServiceRegistry.attemptService();
        QuizAttempt attempt;
        try {
            attempt = attemptService.getAttemptById(attemptId);
        } catch (SecurityException se) {
            WebAppUtils.sendErrorPage(req, resp, HttpServletResponse.SC_FORBIDDEN, "Access Denied", se.getMessage());
            return;
        }

        if (attempt == null) {
            WebAppUtils.setFlashError(req, "Quiz attempt not found.");
            resp.sendRedirect(req.getContextPath() + "/participant/dashboard");
            return;
        }

        if (attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
            ServiceRegistry.auditService().recordEvent(participant, null, null, "DUPLICATE_SUBMIT_BLOCKED",
                    "Attempt #" + attemptId, "Blocked duplicate submission for already-graded attempt",
                    WebAppUtils.getClientIp(req), "ALERT");
            WebAppUtils.setFlashError(req, "Duplicate submission prevented: this attempt has already been graded.");
            resp.sendRedirect(req.getContextPath() + "/quiz/result?attemptId=" + attemptId);
            return;
        }

        HttpSession session = req.getSession(true);
        Map<Integer, Integer> mergedAnswers = new HashMap<>(getOrCreateSessionAnswerMap(session, attemptId));

        List<Question> questions = ServiceRegistry.questionService().getQuestionsByQuizId(attempt.getQuizId());
        for (Question q : questions) {
            int chosenOptionId = WebAppUtils.parsePositiveInt(req.getParameter("q_" + q.getId()), 0);
            if (chosenOptionId > 0 && isOptionValidForQuestion(attempt.getQuizId(), q.getId(), chosenOptionId)) {
                mergedAnswers.put(q.getId(), chosenOptionId);
            }
        }

        try {
            QuizAttempt graded = attemptService.submitAttempt(attemptId, mergedAnswers, clientExpired);
            session.removeAttribute(SESSION_ANSWERS_PREFIX + attemptId);
            session.removeAttribute(SESSION_WARNINGS_PREFIX + attemptId);
            if (graded.getStatus() == AttemptStatus.TIME_EXPIRED) {
                ServiceRegistry.auditService().recordEvent(participant, null, null, "ATTEMPT_AUTO_SUBMITTED",
                        "Attempt #" + attemptId, "Auto-submitted on timer expiry (score=" + graded.getScore() + "/" + graded.getTotalQuestions() + ")",
                        WebAppUtils.getClientIp(req), "WARNING");
                WebAppUtils.setFlashSuccess(req, "Time expired — your quiz was automatically submitted and graded.");
            } else {
                ServiceRegistry.auditService().recordEvent(participant, null, null, "ATTEMPT_SUBMITTED",
                        "Attempt #" + attemptId, "Submitted attempt (score=" + graded.getScore() + "/" + graded.getTotalQuestions() + ")",
                        WebAppUtils.getClientIp(req), "INFO");
                WebAppUtils.setFlashSuccess(req, "Quiz submitted and graded successfully!");
            }
            resp.sendRedirect(req.getContextPath() + "/quiz/result?attemptId=" + attemptId);
        } catch (ValidationException ve) {
            // Handles concurrent duplicate submission race condition cleanly
            session.removeAttribute(SESSION_ANSWERS_PREFIX + attemptId);
            WebAppUtils.setFlashError(req, ve.getMessage());
            resp.sendRedirect(req.getContextPath() + "/quiz/result?attemptId=" + attemptId);
        } catch (Exception ex) {
            WebAppUtils.setFlashError(req, WebAppUtils.toSafeErrorMessage(ex));
            resp.sendRedirect(req.getContextPath() + "/participant/dashboard");
        }
    }

    private void handleResult(HttpServletRequest req, HttpServletResponse resp, User participant)
            throws ServletException, IOException {
        int attemptId = WebAppUtils.parsePositiveInt(req.getParameter("attemptId"), 0);
        try {
            QuizAttempt attempt = ServiceRegistry.attemptService().getAttemptById(attemptId);
            if (attempt == null) {
                WebAppUtils.setFlashError(req, "Result not found.");
                resp.sendRedirect(req.getContextPath() + "/participant/dashboard");
                return;
            }
            if (attempt.getStatus() == AttemptStatus.IN_PROGRESS) {
                resp.sendRedirect(req.getContextPath() + "/quiz/take?attemptId=" + attemptId);
                return;
            }
            AttemptPerformanceDetail detail = ServiceRegistry.reportService()
                    .getAttemptPerformance(attemptId, participant.getId());
            req.setAttribute("detail", detail);
            WebAppUtils.forward(req, resp, "/WEB-INF/views/participant/quiz-result.jsp");
        } catch (SecurityException se) {
            WebAppUtils.sendErrorPage(req, resp, HttpServletResponse.SC_FORBIDDEN, "Access Denied", se.getMessage());
        } catch (Exception ex) {
            WebAppUtils.setFlashError(req, WebAppUtils.toSafeErrorMessage(ex));
            resp.sendRedirect(req.getContextPath() + "/participant/dashboard");
        }
    }

    private long calculateRemainingSeconds(QuizAttempt attempt, Quiz quiz) {
        if (attempt.getStartedAt() == null) {
            return quiz.getDurationMinutes() * 60L;
        }
        LocalDateTime deadline = attempt.getStartedAt().plusMinutes(quiz.getDurationMinutes());
        return Duration.between(LocalDateTime.now(), deadline).getSeconds();
    }

    private int countFinishedAttempts(int participantId, int quizId) {
        int count = 0;
        for (QuizAttempt a : ServiceRegistry.attemptService().getAttemptsByParticipantAndQuiz(participantId, quizId)) {
            if (a.getStatus() != AttemptStatus.IN_PROGRESS) {
                count++;
            }
        }
        return count;
    }

    private boolean isOptionValidForQuestion(int quizId, int questionId, int optionId) {
        Question q = ServiceRegistry.questionService().getQuestionById(questionId);
        if (q == null || q.getQuizId() != quizId) {
            return false;
        }
        List<Option> opts = ServiceRegistry.questionService().getOptionsByQuestionId(questionId);
        for (Option opt : opts) {
            if (opt.getId() == optionId) {
                return true;
            }
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    private Map<Integer, Integer> getOrCreateSessionAnswerMap(HttpSession session, int attemptId) {
        String key = SESSION_ANSWERS_PREFIX + attemptId;
        Object existing = session.getAttribute(key);
        if (existing instanceof Map<?, ?> map) {
            return (Map<Integer, Integer>) map;
        }
        Map<Integer, Integer> fresh = new ConcurrentHashMap<>();
        session.setAttribute(key, fresh);
        return fresh;
    }
}
