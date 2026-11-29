package com.quizplatform.web.servlet;

import com.quizplatform.model.Quiz;
import com.quizplatform.model.QuizStatus;
import com.quizplatform.model.User;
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
 * Admin quiz governance controller: review quizzes across statuses, approve,
 * reject, or remove quizzes safely.
 */
@WebServlet(name = "AdminQuizServlet", urlPatterns = {"/admin/quizzes"})
public class AdminQuizServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String statusParam = req.getParameter("status");
        QuizStatus filterStatus = null;
        if (statusParam != null && !statusParam.isBlank() && !"ALL".equalsIgnoreCase(statusParam)) {
            try {
                filterStatus = QuizStatus.valueOf(statusParam.trim());
            } catch (IllegalArgumentException ignored) {
            }
        }

        List<Quiz> quizzes = ServiceRegistry.quizService().getQuizzesByStatus(filterStatus);

        req.setAttribute("quizzes", quizzes);
        req.setAttribute("filterStatus", filterStatus != null ? filterStatus.name() : "ALL");
        req.setAttribute("statuses", QuizStatus.values());
        req.setAttribute("creatorNames", WebAppUtils.buildUserNameMap());
        req.setAttribute("questionCounts", WebAppUtils.buildQuestionCountMap(quizzes));

        WebAppUtils.forward(req, resp, "/WEB-INF/views/admin/quizzes.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String action = req.getParameter("action");
        int quizId = WebAppUtils.parsePositiveInt(req.getParameter("quizId"), 0);
        String redirectBack = req.getParameter("redirect");
        User admin = WebAppUtils.getAuthenticatedUser(req);

        try {
            if (quizId <= 0) {
                throw new IllegalArgumentException("Invalid quiz identifier.");
            }
            var quizService = ServiceRegistry.quizService();
            if ("approve".equals(action)) {
                if (quizService.getQuestionCountByQuizId(quizId) == 0) {
                    throw new IllegalArgumentException("Cannot approve a quiz with 0 questions.");
                }
                quizService.updateQuizStatus(quizId, QuizStatus.APPROVED);
                ServiceRegistry.auditService().recordEvent(admin, null, null, "QUIZ_APPROVED",
                        "Quiz #" + quizId, "Approved quiz for participants", WebAppUtils.getClientIp(req), "INFO");
                WebAppUtils.setFlashSuccess(req, "Quiz #" + quizId + " has been approved and published.");
            } else if ("reject".equals(action)) {
                quizService.updateQuizStatus(quizId, QuizStatus.REJECTED);
                ServiceRegistry.auditService().recordEvent(admin, null, null, "QUIZ_REJECTED",
                        "Quiz #" + quizId, "Rejected quiz submission", WebAppUtils.getClientIp(req), "WARNING");
                WebAppUtils.setFlashSuccess(req, "Quiz #" + quizId + " has been rejected.");
            } else if ("delete".equals(action)) {
                if (!ServiceRegistry.attemptService().getAttemptsByQuiz(quizId).isEmpty()) {
                    throw new IllegalArgumentException("Cannot delete quiz #" + quizId + " because participant attempts exist.");
                }
                quizService.deleteQuiz(quizId);
                ServiceRegistry.auditService().recordEvent(admin, null, null, "QUIZ_DELETED",
                        "Quiz #" + quizId, "Administrator deleted quiz", WebAppUtils.getClientIp(req), "WARNING");
                WebAppUtils.setFlashSuccess(req, "Quiz #" + quizId + " has been deleted.");
            } else {
                WebAppUtils.setFlashError(req, "Unsupported quiz action.");
            }
        } catch (Exception ex) {
            WebAppUtils.setFlashError(req, WebAppUtils.toSafeErrorMessage(ex));
        }

        String target = "/admin/dashboard".equals(redirectBack) ? "/admin/dashboard" : "/admin/quizzes";
        resp.sendRedirect(req.getContextPath() + target);
    }
}
