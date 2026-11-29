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
import java.util.List;

/**
 * Admin user management controller: search, role/status filtering, create, update,
 * activate/deactivate, and delete users through UserService.
 */
@WebServlet(name = "AdminUserServlet", urlPatterns = {"/admin/users"})
public class AdminUserServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String search = req.getParameter("q");
        String roleParam = req.getParameter("role");
        String activeParam = req.getParameter("active");

        UserRole roleFilter = null;
        if (roleParam != null && !roleParam.isBlank() && !"ALL".equalsIgnoreCase(roleParam)) {
            try {
                roleFilter = UserRole.valueOf(roleParam.trim());
            } catch (IllegalArgumentException ignored) {
            }
        }

        Boolean activeFilter = null;
        if ("true".equalsIgnoreCase(activeParam)) {
            activeFilter = Boolean.TRUE;
        } else if ("false".equalsIgnoreCase(activeParam)) {
            activeFilter = Boolean.FALSE;
        }

        List<User> users = ServiceRegistry.userService().searchAndFilterUsers(search, roleFilter, activeFilter);
        req.setAttribute("users", users);
        req.setAttribute("filterQ", search != null ? search : "");
        req.setAttribute("filterRole", roleFilter != null ? roleFilter.name() : "ALL");
        req.setAttribute("filterActive", activeFilter != null ? activeFilter.toString() : "ALL");
        req.setAttribute("roles", UserRole.values());

        int editId = WebAppUtils.parsePositiveInt(req.getParameter("editId"), 0);
        if (editId > 0) {
            User editUser = ServiceRegistry.userService().getUserById(editId);
            if (editUser != null) {
                editUser.setPassword(null);
                req.setAttribute("editUser", editUser);
            }
        }

        WebAppUtils.forward(req, resp, "/WEB-INF/views/admin/users.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String action = req.getParameter("action");
        User currentAdmin = WebAppUtils.getAuthenticatedUser(req);
        var userService = ServiceRegistry.userService();

        try {
            if ("create".equals(action)) {
                User created = handleCreate(req, userService);
                ServiceRegistry.auditService().recordEvent(
                        currentAdmin, null, null, "USER_CREATED", "User #" + created.getId(),
                        "Created " + created.getRole() + " account (" + created.getEmail() + ")",
                        WebAppUtils.getClientIp(req), "INFO");
                WebAppUtils.setFlashSuccess(req, "User account created successfully.");
            } else if ("update".equals(action)) {
                User updated = handleUpdate(req, currentAdmin, userService);
                ServiceRegistry.auditService().recordEvent(
                        currentAdmin, null, null, "USER_UPDATED", "User #" + updated.getId(),
                        "Updated user (" + updated.getEmail() + ", role=" + updated.getRole() + ", active=" + updated.isActive() + ")",
                        WebAppUtils.getClientIp(req), "INFO");
                WebAppUtils.setFlashSuccess(req, "User account updated successfully.");
            } else if ("toggleStatus".equals(action)) {
                int userId = WebAppUtils.parsePositiveInt(req.getParameter("userId"), 0);
                boolean targetActive = Boolean.parseBoolean(req.getParameter("active"));
                if (currentAdmin != null && currentAdmin.getId() == userId && !targetActive) {
                    WebAppUtils.setFlashError(req, "You cannot deactivate your own administrator account.");
                } else if (userId <= 0 || !userService.setUserActiveStatus(userId, targetActive)) {
                    WebAppUtils.setFlashError(req, "Unable to update user status.");
                } else {
                    ServiceRegistry.auditService().recordEvent(
                            currentAdmin, null, null, "USER_STATUS_CHANGED", "User #" + userId,
                            "Changed active status to " + targetActive,
                            WebAppUtils.getClientIp(req), "WARNING");
                    WebAppUtils.setFlashSuccess(req, "User status updated to " + (targetActive ? "Active" : "Inactive") + ".");
                }
            } else if ("delete".equals(action)) {
                int userId = WebAppUtils.parsePositiveInt(req.getParameter("userId"), 0);
                if (currentAdmin != null && currentAdmin.getId() == userId) {
                    WebAppUtils.setFlashError(req, "You cannot delete your own administrator account.");
                } else if (userId <= 0 || !userService.deleteUser(userId)) {
                    WebAppUtils.setFlashError(req, "User could not be deleted.");
                } else {
                    ServiceRegistry.auditService().recordEvent(
                            currentAdmin, null, null, "USER_DELETED", "User #" + userId,
                            "Deleted user account #" + userId,
                            WebAppUtils.getClientIp(req), "WARNING");
                    WebAppUtils.setFlashSuccess(req, "User account deleted.");
                }
            } else {
                WebAppUtils.setFlashError(req, "Unsupported user management action.");
            }
        } catch (Exception ex) {
            WebAppUtils.setFlashError(req, WebAppUtils.toSafeErrorMessage(ex));
        }

        resp.sendRedirect(req.getContextPath() + "/admin/users");
    }

    private User handleCreate(HttpServletRequest req, com.quizplatform.service.UserService userService) {
        String name = req.getParameter("name");
        String email = req.getParameter("email");
        String password = req.getParameter("password");
        String roleRaw = req.getParameter("role");
        boolean active = "true".equalsIgnoreCase(req.getParameter("active")) || "on".equalsIgnoreCase(req.getParameter("active"));

        if (ValidationUtil.isBlank(name) || name.trim().length() < 2) {
            throw new IllegalArgumentException("User name must be at least 2 characters.");
        }
        if (!ValidationUtil.isValidEmail(email)) {
            throw new IllegalArgumentException("Please provide a valid email address.");
        }
        if (password == null || password.length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters.");
        }
        UserRole role = parseRole(roleRaw);
        User user = new User(name.trim(), email.trim(), password, role);
        user.setActive(active);
        return userService.createUser(user);
    }

    private User handleUpdate(HttpServletRequest req, User currentAdmin, com.quizplatform.service.UserService userService) {
        int userId = WebAppUtils.parsePositiveInt(req.getParameter("userId"), 0);
        User existing = userService.getUserById(userId);
        if (existing == null) {
            throw new IllegalArgumentException("Selected user was not found.");
        }

        String name = req.getParameter("name");
        String email = req.getParameter("email");
        String password = req.getParameter("password");
        UserRole role = parseRole(req.getParameter("role"));
        boolean active = "true".equalsIgnoreCase(req.getParameter("active")) || "on".equalsIgnoreCase(req.getParameter("active"));

        if (ValidationUtil.isBlank(name) || name.trim().length() < 2) {
            throw new IllegalArgumentException("User name must be at least 2 characters.");
        }
        if (!ValidationUtil.isValidEmail(email)) {
            throw new IllegalArgumentException("Please provide a valid email address.");
        }
        if (currentAdmin != null && currentAdmin.getId() == userId) {
            if (!active) {
                throw new IllegalArgumentException("You cannot deactivate your own administrator account.");
            }
            if (role != UserRole.ADMIN) {
                throw new IllegalArgumentException("You cannot remove your own ADMIN role.");
            }
        }

        User dupCheck = userService.getUserByEmail(email.trim());
        if (dupCheck != null && dupCheck.getId() != userId) {
            throw new IllegalArgumentException("Another account already uses this email address.");
        }

        existing.setName(name.trim());
        existing.setEmail(email.trim());
        existing.setRole(role);
        existing.setActive(active);
        if (password != null && !password.isBlank()) {
            if (password.length() < 6) {
                throw new IllegalArgumentException("New password must be at least 6 characters.");
            }
            existing.setPassword(password);
        } else {
            existing.setPassword(null);
        }
        userService.updateUser(existing);
        return existing;
    }

    private UserRole parseRole(String roleRaw) {
        try {
            return UserRole.valueOf(roleRaw != null ? roleRaw.trim() : "");
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid user role selected.");
        }
    }
}
