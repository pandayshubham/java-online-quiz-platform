package com.quizplatform.web.servlet;

import com.quizplatform.model.LeaderboardEntry;
import com.quizplatform.model.Quiz;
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
 * Leaderboard controller: displays global rankings and per-quiz rankings
 * backed by LeaderboardService and MySQL aggregation queries.
 */
@WebServlet(name = "LeaderboardServlet", urlPatterns = {"/leaderboard"})
public class LeaderboardServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        var leaderboardService = ServiceRegistry.leaderboardService();
        boolean enabled = leaderboardService.isLeaderboardEnabled();
        req.setAttribute("leaderboardDisabled", !enabled);

        if (enabled) {
            List<Quiz> quizzes = ServiceRegistry.quizService().getApprovedQuizzes();
            List<LeaderboardEntry> globalEntries = leaderboardService.getGlobalLeaderboard();

            int selectedQuizId = WebAppUtils.parsePositiveInt(req.getParameter("quizId"), 0);
            if (selectedQuizId == 0 && !quizzes.isEmpty()) {
                selectedQuizId = quizzes.get(0).getId();
            }

            Quiz selectedQuiz = selectedQuizId > 0 ? ServiceRegistry.quizService().getQuizById(selectedQuizId) : null;
            List<LeaderboardEntry> quizEntries = selectedQuiz != null
                    ? leaderboardService.getQuizLeaderboard(selectedQuiz.getId())
                    : List.of();

            req.setAttribute("quizzes", quizzes);
            req.setAttribute("selectedQuiz", selectedQuiz);
            req.setAttribute("globalEntries", globalEntries);
            req.setAttribute("quizEntries", quizEntries);
        }

        WebAppUtils.forward(req, resp, "/WEB-INF/views/common/leaderboard.jsp");
    }
}
