package com.quizplatform.web.servlet;

import com.quizplatform.model.Option;
import com.quizplatform.model.Question;
import com.quizplatform.model.Quiz;
import com.quizplatform.model.User;
import com.quizplatform.web.util.ServiceRegistry;
import com.quizplatform.web.util.WebAppUtils;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Quiz Creator question & answer-option management controller.
 * Enforces quiz ownership and 4-option (A-D) single-correct-answer validation.
 */
@WebServlet(name = "CreatorQuestionServlet", urlPatterns = {"/creator/questions"})
public class CreatorQuestionServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User creator = WebAppUtils.getAuthenticatedUser(req);
        int quizId = WebAppUtils.parsePositiveInt(req.getParameter("quizId"), 0);

        Quiz quiz = ServiceRegistry.quizService().getQuizById(quizId);
        if (quiz == null) {
            WebAppUtils.setFlashError(req, "Quiz not found.");
            resp.sendRedirect(req.getContextPath() + "/creator/quizzes");
            return;
        }
        if (quiz.getCreatorId() != creator.getId()) {
            WebAppUtils.sendErrorPage(req, resp, HttpServletResponse.SC_FORBIDDEN,
                    "Access Denied", "You can only manage questions for your own quizzes.");
            return;
        }

        var questionService = ServiceRegistry.questionService();
        List<Question> questions = questionService.getQuestionsByQuizId(quizId);
        Map<Integer, List<Option>> optionsMap = new HashMap<>();
        for (Question q : questions) {
            optionsMap.put(q.getId(), questionService.getOptionsByQuestionId(q.getId()));
        }

        int editId = WebAppUtils.parsePositiveInt(req.getParameter("editId"), 0);
        if (editId > 0) {
            Question editQuestion = questionService.getQuestionById(editId);
            if (editQuestion != null && editQuestion.getQuizId() == quizId) {
                req.setAttribute("editQuestion", editQuestion);
                List<Option> editOpts = questionService.getOptionsByQuestionId(editId);
                Map<String, String> optTextByLabel = new HashMap<>();
                String correctLabel = "A";
                for (Option o : editOpts) {
                    optTextByLabel.put(o.getOptionLabel(), o.getOptionText());
                    if (o.isCorrect()) {
                        correctLabel = o.getOptionLabel();
                    }
                }
                req.setAttribute("optTextByLabel", optTextByLabel);
                req.setAttribute("correctLabel", correctLabel);
            }
        }

        req.setAttribute("quiz", quiz);
        req.setAttribute("questions", questions);
        req.setAttribute("optionsMap", optionsMap);
        WebAppUtils.forward(req, resp, "/WEB-INF/views/creator/questions.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User creator = WebAppUtils.getAuthenticatedUser(req);
        int quizId = WebAppUtils.parsePositiveInt(req.getParameter("quizId"), 0);
        String action = req.getParameter("action");

        try {
            Quiz quiz = ServiceRegistry.quizService().getQuizById(quizId);
            if (quiz == null || quiz.getCreatorId() != creator.getId()) {
                throw new SecurityException("Access Denied: You do not own this quiz.");
            }

            var questionService = ServiceRegistry.questionService();
            if ("create".equals(action)) {
                Question q = new Question();
                q.setQuizId(quizId);
                q.setQuestionText(trimOrEmpty(req.getParameter("questionText")));
                q.setExplanation(trimOrEmpty(req.getParameter("explanation")));
                int order = WebAppUtils.parsePositiveInt(req.getParameter("questionOrder"), 0);
                q.setQuestionOrder(order > 0 ? order : questionService.getNextQuestionOrder(quizId));

                List<Option> options = buildOptionsFromRequest(req, 0);
                questionService.createQuestion(q, options);
                WebAppUtils.setFlashSuccess(req, "Question added successfully.");
            } else if ("update".equals(action)) {
                int questionId = WebAppUtils.parsePositiveInt(req.getParameter("questionId"), 0);
                Question existing = questionService.getQuestionById(questionId);
                if (existing == null || existing.getQuizId() != quizId) {
                    throw new IllegalArgumentException("Question does not belong to this quiz.");
                }
                existing.setQuestionText(trimOrEmpty(req.getParameter("questionText")));
                existing.setExplanation(trimOrEmpty(req.getParameter("explanation")));
                int order = WebAppUtils.parsePositiveInt(req.getParameter("questionOrder"), existing.getQuestionOrder());
                existing.setQuestionOrder(order);

                List<Option> options = buildOptionsFromRequest(req, questionId);
                questionService.updateQuestion(existing, options);
                WebAppUtils.setFlashSuccess(req, "Question updated successfully.");
            } else if ("delete".equals(action)) {
                int questionId = WebAppUtils.parsePositiveInt(req.getParameter("questionId"), 0);
                Question existing = questionService.getQuestionById(questionId);
                if (existing == null || existing.getQuizId() != quizId) {
                    throw new IllegalArgumentException("Question does not belong to this quiz.");
                }
                questionService.deleteQuestion(questionId);
                WebAppUtils.setFlashSuccess(req, "Question deleted.");
            } else {
                WebAppUtils.setFlashError(req, "Unsupported question action.");
            }
        } catch (Exception ex) {
            WebAppUtils.setFlashError(req, WebAppUtils.toSafeErrorMessage(ex));
        }

        resp.sendRedirect(req.getContextPath() + "/creator/questions?quizId=" + quizId);
    }

    private List<Option> buildOptionsFromRequest(HttpServletRequest req, int questionId) {
        String correctLabel = trimOrEmpty(req.getParameter("correctOption")).toUpperCase();
        String[] labels = {"A", "B", "C", "D"};
        List<Option> options = new ArrayList<>(4);
        for (String label : labels) {
            String text = trimOrEmpty(req.getParameter("option" + label));
            options.add(new Option(questionId, text, label, label.equals(correctLabel)));
        }
        return options;
    }

    private String trimOrEmpty(String value) {
        return value == null ? "" : value.trim();
    }
}
