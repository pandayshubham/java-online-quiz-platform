package com.quizplatform.web.servlet;

import com.quizplatform.model.AttemptStatus;
import com.quizplatform.model.QuizAttempt;
import com.quizplatform.model.User;
import com.quizplatform.model.report.ParticipantPerformanceSummary;
import com.quizplatform.model.report.QuizPerformanceSummary;
import com.quizplatform.util.CsvReportExporter;
import com.quizplatform.web.util.ServiceRegistry;
import com.quizplatform.web.util.WebAppUtils;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Participant attempt history, quiz-by-quiz performance analytics, and CSV export controller.
 */
@WebServlet(name = "ParticipantHistoryServlet", urlPatterns = {"/participant/history", "/participant/export-csv"})
public class ParticipantHistoryServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User participant = WebAppUtils.getAuthenticatedUser(req);
        int userId = participant.getId();

        var reportService = ServiceRegistry.reportService();

        List<QuizAttempt> attempts = reportService.getParticipantHistory(userId);
        Map<Integer, String> quizTitles = WebAppUtils.buildQuizTitleMap(null, attempts);
        Set<Integer> attemptedQuizIds = new LinkedHashSet<>();

        for (QuizAttempt a : attempts) {
            attemptedQuizIds.add(a.getQuizId());
        }

        if ("/participant/export-csv".equals(req.getServletPath())) {
            File tempCsv = Files.createTempFile("quizforge_history_", ".csv").toFile();
            try {
                new CsvReportExporter().export(tempCsv, attempts, quizTitles);
                byte[] bytes = Files.readAllBytes(tempCsv.toPath());
                resp.setContentType("text/csv; charset=UTF-8");
                resp.setHeader("Content-Disposition", "attachment; filename=\"quizforge-attempt-history.csv\"");
                resp.getOutputStream().write(bytes);
            } finally {
                tempCsv.delete();
            }
            return;
        }

        ParticipantPerformanceSummary summary = reportService.getParticipantSummary(userId);
        List<QuizPerformanceSummary> quizBreakdown = new ArrayList<>();
        for (Integer qId : attemptedQuizIds) {
            quizBreakdown.add(reportService.getParticipantQuizPerformance(userId, qId));
        }

        // Chronological order (oldest -> newest) of up to 8 finished attempts for trend chart
        List<QuizAttempt> trendAttempts = new ArrayList<>();
        for (QuizAttempt a : attempts) {
            if (a.getStatus() != AttemptStatus.IN_PROGRESS) {
                trendAttempts.add(a);
                if (trendAttempts.size() == 8) break;
            }
        }
        Collections.reverse(trendAttempts);

        req.setAttribute("summary", summary);
        req.setAttribute("attempts", attempts);
        req.setAttribute("quizTitles", quizTitles);
        req.setAttribute("quizBreakdown", quizBreakdown);
        req.setAttribute("trendAttempts", trendAttempts);
        req.setAttribute("recommendations", ServiceRegistry.recommendationService().getParticipantRecommendations(userId));

        WebAppUtils.forward(req, resp, "/WEB-INF/views/participant/history.jsp");
    }
}
