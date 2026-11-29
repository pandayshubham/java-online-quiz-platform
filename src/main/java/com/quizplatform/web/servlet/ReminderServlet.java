package com.quizplatform.web.servlet;

import com.quizplatform.model.Quiz;
import com.quizplatform.model.QuizReminder;
import com.quizplatform.model.User;
import com.quizplatform.web.util.ServiceRegistry;
import com.quizplatform.web.util.WebAppUtils;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Participant quiz reminder scheduling controller.
 */
@WebServlet(name = "ReminderServlet", urlPatterns = {"/participant/reminders"})
public class ReminderServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User participant = WebAppUtils.getAuthenticatedUser(req);
        var reminderService = ServiceRegistry.reminderService();

        boolean enabled = reminderService.isRemindersEnabled();
        req.setAttribute("remindersDisabled", !enabled);

        if (enabled) {
            reminderService.processDueReminders();
            List<QuizReminder> reminders = reminderService.getRemindersForParticipant(participant.getId());
            List<Quiz> quizzes = ServiceRegistry.quizService().getApprovedQuizzes();
            Map<Integer, String> quizTitles = new HashMap<>();
            for (Quiz q : quizzes) {
                quizTitles.put(q.getId(), q.getTitle());
            }
            req.setAttribute("reminders", reminders);
            req.setAttribute("quizzes", quizzes);
            req.setAttribute("quizTitles", quizTitles);
        }

        WebAppUtils.forward(req, resp, "/WEB-INF/views/participant/reminders.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User participant = WebAppUtils.getAuthenticatedUser(req);
        String action = req.getParameter("action");
        var reminderService = ServiceRegistry.reminderService();

        try {
            if ("create".equals(action)) {
                int quizId = WebAppUtils.parsePositiveInt(req.getParameter("quizId"), 0);
                String timeRaw = req.getParameter("reminderTime");
                if (timeRaw == null || timeRaw.isBlank()) {
                    throw new IllegalArgumentException("Please select a date and time for your reminder.");
                }
                LocalDateTime reminderTime = LocalDateTime.parse(timeRaw.trim());
                reminderService.scheduleReminder(participant.getId(), quizId, reminderTime);
                WebAppUtils.setFlashSuccess(req, "Quiz reminder scheduled successfully.");
            } else if ("cancel".equals(action)) {
                int reminderId = WebAppUtils.parsePositiveInt(req.getParameter("reminderId"), 0);
                if (reminderService.cancelReminder(reminderId, participant.getId())) {
                    WebAppUtils.setFlashSuccess(req, "Reminder cancelled.");
                } else {
                    WebAppUtils.setFlashError(req, "Unable to cancel reminder.");
                }
            }
        } catch (DateTimeParseException dte) {
            WebAppUtils.setFlashError(req, "Invalid reminder date/time format.");
        } catch (Exception ex) {
            WebAppUtils.setFlashError(req, WebAppUtils.toSafeErrorMessage(ex));
        }

        resp.sendRedirect(req.getContextPath() + "/participant/reminders");
    }
}
