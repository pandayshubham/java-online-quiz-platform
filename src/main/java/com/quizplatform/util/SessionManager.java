package com.quizplatform.util;

import com.quizplatform.model.User;
import com.quizplatform.model.UserRole;

/**
 * Global in-memory session manager for the currently authenticated user.
 * Thread-safe singleton/static utility for the desktop application.
 * Note: Never retains raw passwords in memory.
 */
public class SessionManager {

    private static User currentUser = null;
    private static final ThreadLocal<User> requestUser = new ThreadLocal<>();

    private SessionManager() {
    }

    /**
     * Returns a sanitized clone of the given user with password cleared.
     */
    private static User sanitize(User user) {
        return new User(
                user.getId(),
                user.getName(),
                user.getEmail(),
                null, // Password cleared from session
                user.getRole(),
                user.isActive(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }

    /**
     * Binds an authenticated user to the current request thread (used by Servlet filters).
     * Isolates concurrent web requests without mutating the desktop session.
     */
    public static void bindRequestUser(User user) {
        if (user == null) {
            requestUser.remove();
            return;
        }
        requestUser.set(sanitize(user));
    }

    /**
     * Clears the request-scoped user binding at the end of HTTP request processing.
     */
    public static void clearRequestUser() {
        requestUser.remove();
    }

    /**
     * Initializes the session with the authenticated user.
     * Sanitizes the user object to ensure passwords are removed from memory.
     */
    public static synchronized void login(User user) {
        if (user == null) {
            throw new IllegalArgumentException("User cannot be null during session login.");
        }
        // Clone user details without password for memory security
        currentUser = sanitize(user);
    }

    /**
     * Returns the currently authenticated user, or null if no active session exists.
     */
    public static synchronized User getCurrentUser() {
        User threadUser = requestUser.get();
        return threadUser != null ? threadUser : currentUser;
    }

    /**
     * Checks if a user is currently logged into the session.
     */
    public static synchronized boolean isLoggedIn() {
        return getCurrentUser() != null;
    }

    /**
     * Terminates the current session by clearing stored user details.
     */
    public static synchronized void logout() {
        currentUser = null;
        requestUser.remove();
    }

    /**
     * Checks if the active user possesses the specified role.
     */
    public static synchronized boolean hasRole(UserRole role) {
        User active = getCurrentUser();
        return active != null && active.getRole() == role;
    }
}
