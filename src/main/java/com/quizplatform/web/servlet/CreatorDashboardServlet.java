package com.quizplatform.web.servlet;

import com.quizplatform.model.Quiz;
import com.quizplatform.model.QuizAttempt;
import com.quizplatform.model.QuizStatus;
import com.quizplatform.model.User;
import com.quizplatform.model.report.CreatorPerformanceSummary;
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
 * Quiz Creator Dashboard controller: loads creator KPIs, quiz portfolio summary,
 * and recent participant attempts on the creator's quizzes.
 */
@WebServlet(name = "CreatorDashboardServlet", urlPatterns = {"/creator/dashboard"})
public class CreatorDashboardServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User creator = WebAppUtils.getAuthenticatedUser(req);
        var quizService = ServiceRegistry.quizService();
        var reportService = ServiceRegistry.reportService();

        int creatorId = creator.getId();
        List<Quiz> quizzes = quizService.getQuizzesByCreator(creatorId);
        CreatorPerformanceSummary summary = reportService.getCreatorSummary(creatorId);
        List<QuizAttempt> attempts = reportService.getCreatorAttempts(creatorId);

        req.setAttribute("totalQuizzes", quizService.getQuizCountByCreator(creatorId));
        req.setAttribute("approvedQuizzes", quizService.getQuizCountByCreatorAndStatus(creatorId, QuizStatus.APPROVED));
        req.setAttribute("pendingQuizzes", quizService.getQuizCountByCreatorAndStatus(creatorId, QuizStatus.PENDING_APPROVAL));
        req.setAttribute("draftQuizzes", quizService.getQuizCountByCreatorAndStatus(creatorId, QuizStatus.DRAFT));
        req.setAttribute("totalQuestions", quizService.getTotalQuestionsCountByCreator(creatorId));
        req.setAttribute("totalAttempts", quizService.getTotalAttemptsCountByCreator(creatorId));
        req.setAttribute("creatorSummary", summary);
        req.setAttribute("quizzes", quizzes);
        req.setAttribute("recentAttempts", attempts.size() > 10 ? attempts.subList(0, 10) : attempts);
        req.setAttribute("questionCounts", WebAppUtils.buildQuestionCountMap(quizzes));
        req.setAttribute("quizTitles", WebAppUtils.buildQuizTitleMap(quizzes, attempts));
        req.setAttribute("participantNames", WebAppUtils.buildUserNameMap());

        WebAppUtils.forward(req, resp, "/WEB-INF/views/creator/dashboard.jsp");
    }
}
