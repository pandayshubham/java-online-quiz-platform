package com.quizplatform.web.servlet;

import com.quizplatform.model.Notification;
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
 * In-app notifications center controller: view, mark read, and delete notifications.
 */
@WebServlet(name = "NotificationServlet", urlPatterns = {"/notifications"})
public class NotificationServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User currentUser = WebAppUtils.getAuthenticatedUser(req);
        var notifService = ServiceRegistry.notificationService();
        List<Notification> notifications = notifService.getNotificationsForUser(currentUser.getId());
        req.setAttribute("notifications", notifications);
        WebAppUtils.forward(req, resp, "/WEB-INF/views/common/notifications.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User currentUser = WebAppUtils.getAuthenticatedUser(req);
        String action = req.getParameter("action");
        int notificationId = WebAppUtils.parsePositiveInt(req.getParameter("notificationId"), 0);
        var notifService = ServiceRegistry.notificationService();

        try {
            if ("markAllRead".equals(action)) {
                notifService.markAllAsRead(currentUser.getId());
                WebAppUtils.setFlashSuccess(req, "All notifications marked as read.");
            } else if ("markRead".equals(action) && notificationId > 0) {
                if (ownsNotification(currentUser.getId(), notificationId, notifService)) {
                    notifService.markAsRead(notificationId);
                }
            } else if ("delete".equals(action) && notificationId > 0) {
                if (ownsNotification(currentUser.getId(), notificationId, notifService)) {
                    notifService.deleteNotification(notificationId);
                    WebAppUtils.setFlashSuccess(req, "Notification removed.");
                }
            }
        } catch (Exception ex) {
            WebAppUtils.setFlashError(req, WebAppUtils.toSafeErrorMessage(ex));
        }

        resp.sendRedirect(req.getContextPath() + "/notifications");
    }

    private boolean ownsNotification(int userId, int notificationId, com.quizplatform.service.NotificationService notifService) {
        for (Notification n : notifService.getNotificationsForUser(userId)) {
            if (n.getId() == notificationId) {
                return true;
            }
        }
        return false;
    }
}
