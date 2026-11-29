package com.quizplatform.web.servlet;

import com.quizplatform.model.Quiz;
import com.quizplatform.model.QuizAttempt;
import com.quizplatform.model.UserRole;
import com.quizplatform.model.report.PlatformPerformanceSummary;
import com.quizplatform.web.util.ServiceRegistry;
import com.quizplatform.web.util.WebAppUtils;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

/**
 * Admin Dashboard controller: displays platform statistics, pending quiz approvals,
 * and recent quiz attempt telemetry from MySQL.
 */
@WebServlet(name = "AdminDashboardServlet", urlPatterns = {"/admin/dashboard"})
public class AdminDashboardServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        var userService = ServiceRegistry.userService();
        var quizService = ServiceRegistry.quizService();
        var reportService = ServiceRegistry.reportService();

        req.setAttribute("totalUsers", userService.getTotalUsers());
        req.setAttribute("activeUsers", userService.getActiveUsers());
        req.setAttribute("inactiveUsers", userService.getInactiveUsers());
        req.setAttribute("adminCount", userService.getUserCountByRole(UserRole.ADMIN));
        req.setAttribute("creatorCount", userService.getUserCountByRole(UserRole.QUIZ_CREATOR));
        req.setAttribute("participantCount", userService.getUserCountByRole(UserRole.PARTICIPANT));

        PlatformPerformanceSummary platformSummary = reportService.getPlatformSummary();
        req.setAttribute("platformSummary", platformSummary);

        List<Quiz> pendingQuizzes = quizService.getPendingQuizzes();
        req.setAttribute("pendingQuizzes", pendingQuizzes);

        List<QuizAttempt> recentAttempts = reportService.getRecentPlatformAttempts(10);
        req.setAttribute("recentAttempts", recentAttempts);

        req.setAttribute("userNames", WebAppUtils.buildUserNameMap());
        req.setAttribute("questionCounts", WebAppUtils.buildQuestionCountMap(pendingQuizzes));
        req.setAttribute("quizTitles", WebAppUtils.buildQuizTitleMap(pendingQuizzes, recentAttempts));
        req.setAttribute("auditAlertCount", ServiceRegistry.auditService().getCountBySeverity("ALERT"));

        WebAppUtils.forward(req, resp, "/WEB-INF/views/admin/dashboard.jsp");
    }
}
