package com.quizplatform.web.filter;

import com.quizplatform.model.User;
import com.quizplatform.model.UserRole;
import com.quizplatform.util.SessionManager;
import com.quizplatform.web.util.ServiceRegistry;
import com.quizplatform.web.util.WebAppUtils;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

/**
 * Central security, encoding, RBAC, CSRF, and request-context binding filter.
 * Protects authenticated routes, isolates concurrent web sessions via ThreadLocal
 * binding in SessionManager, and prevents unauthorized role access.
 */
@WebFilter("/*")
public class AuthenticationFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        req.setCharacterEncoding("UTF-8");
        resp.setCharacterEncoding("UTF-8");
        resp.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        resp.setHeader("Pragma", "no-cache");

        String ctxPath = req.getContextPath();
        String uri = req.getRequestURI();
        String path = uri.startsWith(ctxPath) ? uri.substring(ctxPath.length()) : uri;
        if (path.isEmpty()) {
            path = "/";
        }

        // Allow public resources and authentication entry points without login
        if (isPublicPath(path)) {
            chain.doFilter(request, response);
            return;
        }

        User user = WebAppUtils.getAuthenticatedUser(req);
        if (user == null) {
            WebAppUtils.setFlashError(req, "Please sign in to continue.");
            resp.sendRedirect(ctxPath + "/login");
            return;
        }

        // Verify user account remains active
        User freshUser = ServiceRegistry.userService().getUserById(user.getId());
        if (freshUser == null || !freshUser.isActive()) {
            HttpSession session = req.getSession(false);
            if (session != null) {
                session.invalidate();
            }
            WebAppUtils.setFlashError(req, "Your session has expired or your account was deactivated.");
            resp.sendRedirect(ctxPath + "/login");
            return;
        }

        // Enforce CSRF validation on all authenticated POST requests
        if ("POST".equalsIgnoreCase(req.getMethod()) && !WebAppUtils.isValidCsrfToken(req)) {
            ServiceRegistry.auditService().recordEvent(
                    freshUser, freshUser.getEmail(), freshUser.getRole().name(),
                    "CSRF_VALIDATION_FAILED", path,
                    "Rejected POST request with missing or invalid CSRF token",
                    WebAppUtils.getClientIp(req), "ALERT");
            WebAppUtils.sendErrorPage(req, resp, HttpServletResponse.SC_FORBIDDEN,
                    "Invalid Security Token",
                    "Your form submission could not be verified. Please refresh the page and try again.");
            return;
        }

        // Enforce Role-Based Access Control (RBAC) by URL namespace
        if (!isAuthorizedForPath(freshUser.getRole(), path)) {
            ServiceRegistry.auditService().recordEvent(
                    freshUser, freshUser.getEmail(), freshUser.getRole().name(),
                    "UNAUTHORIZED_ACCESS_BLOCKED", path,
                    "Role " + freshUser.getRole() + " attempted to access restricted route " + path,
                    WebAppUtils.getClientIp(req), "ALERT");
            WebAppUtils.sendErrorPage(req, resp, HttpServletResponse.SC_FORBIDDEN,
                    "Access Denied (403)",
                    "You do not have permission to access this area with your current role (" + freshUser.getRole() + ").");
            return;
        }

        // Expose authenticated user, CSRF token, and navbar state to JSP views
        HttpSession session = req.getSession(false);
        req.setAttribute("currentUser", freshUser);
        if (session != null) {
            req.setAttribute("csrfToken", WebAppUtils.getOrCreateCsrfToken(session));
        }
        populateLayoutBadges(req, freshUser);

        // Bind request-scoped user to SessionManager so existing services enforce per-request auth
        SessionManager.bindRequestUser(freshUser);
        try {
            chain.doFilter(request, response);
        } finally {
            SessionManager.clearRequestUser();
        }
    }

    private boolean isPublicPath(String path) {
        return "/".equals(path)
                || "/login".equals(path)
                || "/register".equals(path)
                || "/logout".equals(path)
                || path.startsWith("/assets/");
    }

    private boolean isAuthorizedForPath(UserRole role, String path) {
        if (path.startsWith("/admin/")) {
            return role == UserRole.ADMIN;
        }
        if (path.startsWith("/creator/")) {
            return role == UserRole.QUIZ_CREATOR;
        }
        if (path.startsWith("/participant/") || path.startsWith("/quiz/")) {
            return role == UserRole.PARTICIPANT;
        }
        return true; // /dashboard, /leaderboard, /messages, /notifications
    }

    private void populateLayoutBadges(HttpServletRequest req, User user) {
        try {
            req.setAttribute("unreadNotifications", ServiceRegistry.notificationService().getUnreadCount(user.getId()));
            req.setAttribute("unreadMessages", ServiceRegistry.messageService().getUnreadCount(user.getId()));
            req.setAttribute("leaderboardEnabled", ServiceRegistry.settingsService().isLeaderboardEnabled());
            req.setAttribute("messagingEnabled", ServiceRegistry.settingsService().isMessagingEnabled());
            req.setAttribute("notificationsEnabled", ServiceRegistry.settingsService().isNotificationsEnabled());
            req.setAttribute("remindersEnabled", ServiceRegistry.settingsService().isRemindersEnabled());
        } catch (Exception ignored) {
            // Non-blocking badge hydration
        }
    }
}
