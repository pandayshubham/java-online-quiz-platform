package com.quizplatform.web.servlet;

import com.quizplatform.exception.AuthenticationException;
import com.quizplatform.exception.DatabaseException;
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
 * Handles user login (GET form display, POST authentication & session creation).
 */
@WebServlet(name = "LoginServlet", urlPatterns = {"", "/login"})
public class LoginServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User existing = WebAppUtils.getAuthenticatedUser(req);
        if (existing != null) {
            resp.sendRedirect(req.getContextPath() + WebAppUtils.dashboardPathForRole(existing.getRole()));
            return;
        }
        if ("true".equals(req.getParameter("loggedOut"))) {
            req.setAttribute(WebAppUtils.FLASH_SUCCESS, "You have been signed out successfully.");
        }
        WebAppUtils.forward(req, resp, "/WEB-INF/views/auth/login.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String email = req.getParameter("email");
        String password = req.getParameter("password");
        req.setAttribute("enteredEmail", email != null ? email.trim() : "");

        try {
            User authenticatedUser = ServiceRegistry.authService().authenticate(email, password);

            // Prevent session fixation by invalidating any prior session before creating a fresh one
            HttpSession oldSession = req.getSession(false);
            if (oldSession != null) {
                oldSession.invalidate();
            }

            HttpSession newSession = req.getSession(true);
            newSession.setMaxInactiveInterval(30 * 60); // 30 minutes
            newSession.setAttribute(WebAppUtils.SESSION_USER, authenticatedUser);
            WebAppUtils.getOrCreateCsrfToken(newSession);

            ServiceRegistry.auditService().recordEvent(
                    authenticatedUser, authenticatedUser.getEmail(), authenticatedUser.getRole().name(),
                    "LOGIN_SUCCESS", "Session",
                    "User signed in via web portal",
                    WebAppUtils.getClientIp(req), "INFO");

            resp.sendRedirect(req.getContextPath() + WebAppUtils.dashboardPathForRole(authenticatedUser.getRole()));
        } catch (AuthenticationException ex) {
            ServiceRegistry.auditService().recordEvent(
                    null, email != null ? email.trim() : "", "ANONYMOUS",
                    "LOGIN_FAILED", "Authentication",
                    ex.getMessage(),
                    WebAppUtils.getClientIp(req), "WARNING");
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            req.setAttribute("error", ex.getMessage());
            WebAppUtils.forward(req, resp, "/WEB-INF/views/auth/login.jsp");
        } catch (DatabaseException ex) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            req.setAttribute("error", "Unable to reach the authentication service right now. Please try again.");
            WebAppUtils.forward(req, resp, "/WEB-INF/views/auth/login.jsp");
        }
    }
}
