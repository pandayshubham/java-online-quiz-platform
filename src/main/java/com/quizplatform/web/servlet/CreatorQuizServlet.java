package com.quizplatform.web.servlet;

import com.quizplatform.model.Quiz;
import com.quizplatform.model.QuizAttempt;
import com.quizplatform.model.QuizStatus;
import com.quizplatform.model.User;
import com.quizplatform.model.report.QuizPerformanceSummary;
import com.quizplatform.web.util.ServiceRegistry;
import com.quizplatform.web.util.WebAppUtils;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Quiz Creator quiz lifecycle controller: list, create, edit, delete,
 * submit for admin approval, and view question-by-question quiz analytics.
 */
@WebServlet(name = "CreatorQuizServlet", urlPatterns = {"/creator/quizzes"})
public class CreatorQuizServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User creator = WebAppUtils.getAuthenticatedUser(req);
        String action = req.getParameter("action");
        var quizService = ServiceRegistry.quizService();
        var settingsService = ServiceRegistry.settingsService();

        int defaultDuration = settingsService.getIntSetting("default_quiz_duration", 15);
        int maxDuration = settingsService.getIntSetting("maximum_quiz_duration", 180);
        req.setAttribute("defaultDuration", defaultDuration);
        req.setAttribute("maxDuration", maxDuration);

        if ("new".equals(action)) {
            Quiz blank = new Quiz();
            blank.setDurationMinutes(defaultDuration);
            req.setAttribute("quiz", blank);
            req.setAttribute("isEdit", false);
            WebAppUtils.forward(req, resp, "/WEB-INF/views/creator/quiz-form.jsp");
            return;
        }

        if ("edit".equals(action)) {
            int quizId = WebAppUtils.parsePositiveInt(req.getParameter("id"), 0);
            Quiz quiz = quizService.getQuizById(quizId);
            if (quiz == null || quiz.getCreatorId() != creator.getId()) {
                WebAppUtils.sendErrorPage(req, resp, HttpServletResponse.SC_FORBIDDEN,
                        "Quiz Access Denied", "You can only edit quizzes that you created.");
                return;
            }
            req.setAttribute("quiz", quiz);
            req.setAttribute("isEdit", true);
            WebAppUtils.forward(req, resp, "/WEB-INF/views/creator/quiz-form.jsp");
            return;
        }

        if ("analytics".equals(action)) {
            int quizId = WebAppUtils.parsePositiveInt(req.getParameter("id"), 0);
            try {
                QuizPerformanceSummary summary = ServiceRegistry.reportService()
                        .getCreatorQuizPerformance(creator.getId(), quizId);
                List<QuizAttempt> quizAttempts = ServiceRegistry.attemptService().getAttemptsByQuiz(quizId);
                req.setAttribute("quizSummary", summary);
                req.setAttribute("quizAttempts", quizAttempts);
                req.setAttribute("participantNames", WebAppUtils.buildUserNameMap());
                WebAppUtils.forward(req, resp, "/WEB-INF/views/creator/quiz-analytics.jsp");
            } catch (SecurityException se) {
                WebAppUtils.sendErrorPage(req, resp, HttpServletResponse.SC_FORBIDDEN,
                        "Access Denied", se.getMessage());
            } catch (Exception ex) {
                WebAppUtils.setFlashError(req, WebAppUtils.toSafeErrorMessage(ex));
                resp.sendRedirect(req.getContextPath() + "/creator/quizzes");
            }
            return;
        }

        List<Quiz> quizzes = quizService.getQuizzesByCreator(creator.getId());
        Map<Integer, Integer> attemptCounts = new HashMap<>();
        for (Quiz q : quizzes) {
            attemptCounts.put(q.getId(), ServiceRegistry.attemptService().getAttemptsByQuiz(q.getId()).size());
        }

        req.setAttribute("quizzes", quizzes);
        req.setAttribute("questionCounts", WebAppUtils.buildQuestionCountMap(quizzes));
        req.setAttribute("attemptCounts", attemptCounts);
        WebAppUtils.forward(req, resp, "/WEB-INF/views/creator/quizzes.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User creator = WebAppUtils.getAuthenticatedUser(req);
        String action = req.getParameter("action");
        var quizService = ServiceRegistry.quizService();
        int maxDuration = ServiceRegistry.settingsService().getIntSetting("maximum_quiz_duration", 180);

        try {
            if ("create".equals(action)) {
                String title = req.getParameter("title");
                String description = req.getParameter("description");
                int duration = WebAppUtils.parsePositiveInt(req.getParameter("durationMinutes"), 0);
                if (duration <= 0 || duration > maxDuration) {
                    throw new IllegalArgumentException("Duration must be between 1 and " + maxDuration + " minutes.");
                }
                Quiz quiz = new Quiz(creator.getId(), title != null ? title.trim() : "",
                        description != null ? description.trim() : "", duration, QuizStatus.DRAFT);
                int newId = quizService.createQuiz(quiz);
                ServiceRegistry.auditService().recordEvent(creator, null, null, "QUIZ_CREATED",
                        "Quiz #" + newId, "Created quiz '" + quiz.getTitle() + "'", WebAppUtils.getClientIp(req), "INFO");
                WebAppUtils.setFlashSuccess(req, "Quiz created! Now add questions and options below.");
                resp.sendRedirect(req.getContextPath() + "/creator/questions?quizId=" + newId);
                return;
            } else if ("update".equals(action)) {
                int quizId = WebAppUtils.parsePositiveInt(req.getParameter("quizId"), 0);
                Quiz existing = quizService.getQuizById(quizId);
                if (existing == null || existing.getCreatorId() != creator.getId()) {
                    throw new SecurityException("Access Denied: You do not own this quiz.");
                }
                String title = req.getParameter("title");
                String description = req.getParameter("description");
                int duration = WebAppUtils.parsePositiveInt(req.getParameter("durationMinutes"), 0);
                if (duration <= 0 || duration > maxDuration) {
                    throw new IllegalArgumentException("Duration must be between 1 and " + maxDuration + " minutes.");
                }
                existing.setTitle(title != null ? title.trim() : "");
                existing.setDescription(description != null ? description.trim() : "");
                existing.setDurationMinutes(duration);
                quizService.updateQuiz(existing);
                ServiceRegistry.auditService().recordEvent(creator, null, null, "QUIZ_UPDATED",
                        "Quiz #" + quizId, "Updated quiz details", WebAppUtils.getClientIp(req), "INFO");
                WebAppUtils.setFlashSuccess(req, "Quiz details updated successfully.");
            } else if ("submit".equals(action)) {
                int quizId = WebAppUtils.parsePositiveInt(req.getParameter("quizId"), 0);
                quizService.submitQuizForApproval(quizId);
                ServiceRegistry.auditService().recordEvent(creator, null, null, "QUIZ_SUBMITTED",
                        "Quiz #" + quizId, "Submitted quiz for admin approval", WebAppUtils.getClientIp(req), "INFO");
                WebAppUtils.setFlashSuccess(req, "Quiz submitted to administrators for approval.");
            } else if ("delete".equals(action)) {
                int quizId = WebAppUtils.parsePositiveInt(req.getParameter("quizId"), 0);
                if (!ServiceRegistry.attemptService().getAttemptsByQuiz(quizId).isEmpty()) {
                    throw new IllegalArgumentException("Cannot delete this quiz because participant attempts already exist.");
                }
                quizService.deleteQuiz(quizId);
                ServiceRegistry.auditService().recordEvent(creator, null, null, "QUIZ_DELETED",
                        "Quiz #" + quizId, "Creator deleted quiz", WebAppUtils.getClientIp(req), "WARNING");
                WebAppUtils.setFlashSuccess(req, "Quiz deleted successfully.");
            } else {
                WebAppUtils.setFlashError(req, "Unsupported quiz action.");
            }
        } catch (Exception ex) {
            WebAppUtils.setFlashError(req, WebAppUtils.toSafeErrorMessage(ex));
        }

        resp.sendRedirect(req.getContextPath() + "/creator/quizzes");
    }
}
