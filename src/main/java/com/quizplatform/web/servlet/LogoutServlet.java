package com.quizplatform.web.servlet;

import com.quizplatform.model.User;
import com.quizplatform.web.util.ServiceRegistry;
import com.quizplatform.web.util.WebAppUtils;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

/**
 * Terminates the user's HTTP session and routes back to login,
 * and dispatches /dashboard to the authenticated user's role home.
 */
@WebServlet(name = "LogoutServlet", urlPatterns = {"/logout", "/dashboard"})
public class LogoutServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String path = req.getServletPath();
        if ("/dashboard".equals(path)) {
            User user = WebAppUtils.getAuthenticatedUser(req);
            if (user == null) {
                resp.sendRedirect(req.getContextPath() + "/login");
            } else {
                resp.sendRedirect(req.getContextPath() + WebAppUtils.dashboardPathForRole(user.getRole()));
            }
            return;
        }
        performLogout(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        performLogout(req, resp);
    }

    private void performLogout(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User currentUser = WebAppUtils.getAuthenticatedUser(req);
        if (currentUser != null) {
            ServiceRegistry.auditService().recordEvent(
                    currentUser, currentUser.getEmail(), currentUser.getRole().name(),
                    "LOGOUT", "Session",
                    "User signed out",
                    WebAppUtils.getClientIp(req), "INFO");
        }
        HttpSession session = req.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        resp.sendRedirect(req.getContextPath() + "/login?loggedOut=true");
    }
}
