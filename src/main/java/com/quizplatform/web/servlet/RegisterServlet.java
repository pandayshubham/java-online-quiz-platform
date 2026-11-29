package com.quizplatform.web.servlet;

import com.quizplatform.model.User;
import com.quizplatform.model.UserRole;
import com.quizplatform.util.ValidationUtil;
import com.quizplatform.web.util.ServiceRegistry;
import com.quizplatform.web.util.WebAppUtils;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * Handles participant self-registration with server-side validation and role enforcement.
 */
@WebServlet(name = "RegisterServlet", urlPatterns = {"/register"})
public class RegisterServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User existing = WebAppUtils.getAuthenticatedUser(req);
        if (existing != null) {
            resp.sendRedirect(req.getContextPath() + WebAppUtils.dashboardPathForRole(existing.getRole()));
            return;
        }
        WebAppUtils.forward(req, resp, "/WEB-INF/views/auth/register.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String name = req.getParameter("name");
        String email = req.getParameter("email");
        String password = req.getParameter("password");
        String confirmPassword = req.getParameter("confirmPassword");

        req.setAttribute("enteredName", name != null ? name.trim() : "");
        req.setAttribute("enteredEmail", email != null ? email.trim() : "");

        String error = validateInput(name, email, password, confirmPassword);
        if (error != null) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            req.setAttribute("error", error);
            WebAppUtils.forward(req, resp, "/WEB-INF/views/auth/register.jsp");
            return;
        }

        try {
            // Hardcode PARTICIPANT role server-side to prevent privilege escalation
            User newUser = new User(name.trim(), email.trim(), password, UserRole.PARTICIPANT);
            boolean created = ServiceRegistry.userService().registerUser(newUser);
            if (!created) {
                resp.setStatus(HttpServletResponse.SC_CONFLICT);
                req.setAttribute("error", "An account with this email address already exists.");
                WebAppUtils.forward(req, resp, "/WEB-INF/views/auth/register.jsp");
                return;
            }
            ServiceRegistry.auditService().recordEvent(
                    newUser, newUser.getEmail(), UserRole.PARTICIPANT.name(),
                    "REGISTER_PARTICIPANT", "User #" + newUser.getId(),
                    "New participant self-registered via web portal",
                    WebAppUtils.getClientIp(req), "INFO");
            WebAppUtils.setFlashSuccess(req, "Account created successfully. Please sign in with your credentials.");
            resp.sendRedirect(req.getContextPath() + "/login");
        } catch (Exception ex) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            req.setAttribute("error", WebAppUtils.toSafeErrorMessage(ex));
            WebAppUtils.forward(req, resp, "/WEB-INF/views/auth/register.jsp");
        }
    }

    private String validateInput(String name, String email, String password, String confirmPassword) {
        if (ValidationUtil.isBlank(name) || name.trim().length() < 2) {
            return "Full name must be at least 2 characters.";
        }
        if (name.trim().length() > 100) {
            return "Full name cannot exceed 100 characters.";
        }
        if (!ValidationUtil.isValidEmail(email)) {
            return "Please enter a valid email address.";
        }
        if (password == null || password.length() < 6) {
            return "Password must be at least 6 characters.";
        }
        if (!password.equals(confirmPassword)) {
            return "Passwords do not match.";
        }
        return null;
    }
}
