package com.quizplatform.web.servlet;

import com.quizplatform.model.AttemptStatus;
import com.quizplatform.model.Quiz;
import com.quizplatform.model.QuizAttempt;
import com.quizplatform.model.User;
import com.quizplatform.model.report.ParticipantPerformanceSummary;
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
 * Participant Dashboard controller: displays available approved quizzes,
 * active resumable attempts, personal performance KPIs, and recent history.
 */
@WebServlet(name = "ParticipantDashboardServlet", urlPatterns = {"/participant/dashboard"})
public class ParticipantDashboardServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User participant = WebAppUtils.getAuthenticatedUser(req);
        int userId = participant.getId();

        var quizService = ServiceRegistry.quizService();
        var attemptService = ServiceRegistry.attemptService();
        var reportService = ServiceRegistry.reportService();
        var settingsService = ServiceRegistry.settingsService();

        List<Quiz> availableQuizzes = quizService.getApprovedQuizzes();
        ParticipantPerformanceSummary summary = reportService.getParticipantSummary(userId);
        List<QuizAttempt> history = reportService.getParticipantHistory(userId);

        int maxAttempts = settingsService.getIntSetting("maximum_attempts", 3);
        boolean attemptsEnabled = settingsService.isQuizAttemptsEnabled();

        Map<Integer, QuizAttempt> activeAttempts = new HashMap<>();
        Map<Integer, Integer> completedCounts = new HashMap<>();

        for (Quiz q : availableQuizzes) {
            QuizAttempt active = attemptService.getActiveAttempt(q.getId(), userId);
            if (active != null) {
                activeAttempts.put(q.getId(), active);
            }
            int finished = 0;
            for (QuizAttempt a : attemptService.getAttemptsByParticipantAndQuiz(userId, q.getId())) {
                if (a.getStatus() != AttemptStatus.IN_PROGRESS) {
                    finished++;
                }
            }
            completedCounts.put(q.getId(), finished);
        }

        req.setAttribute("availableQuizzes", availableQuizzes);
        req.setAttribute("summary", summary);
        req.setAttribute("recommendations", ServiceRegistry.recommendationService().getParticipantRecommendations(userId));
        req.setAttribute("recentAttempts", history.size() > 6 ? history.subList(0, 6) : history);
        req.setAttribute("questionCounts", WebAppUtils.buildQuestionCountMap(availableQuizzes));
        req.setAttribute("creatorNames", WebAppUtils.buildUserNameMap());
        req.setAttribute("activeAttempts", activeAttempts);
        req.setAttribute("completedCounts", completedCounts);
        req.setAttribute("quizTitles", WebAppUtils.buildQuizTitleMap(availableQuizzes, history));
        req.setAttribute("maxAttempts", maxAttempts);
        req.setAttribute("attemptsEnabled", attemptsEnabled);

        WebAppUtils.forward(req, resp, "/WEB-INF/views/participant/dashboard.jsp");
    }
}
