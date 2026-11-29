package com.quizplatform.web.util;

import com.quizplatform.exception.DatabaseException;
import com.quizplatform.exception.QuizPlatformException;
import com.quizplatform.exception.ValidationException;
import com.quizplatform.model.Quiz;
import com.quizplatform.model.QuizAttempt;
import com.quizplatform.model.User;
import com.quizplatform.model.UserRole;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Shared HTTP request, session, CSRF, flash-message, and error-handling utilities
 * for the QuizForge Servlet MVC layer.
 */
public final class WebAppUtils {

    public static final String SESSION_USER = "authUser";
    public static final String SESSION_CSRF = "csrfToken";
    public static final String FLASH_SUCCESS = "flashSuccess";
    public static final String FLASH_ERROR = "flashError";

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private WebAppUtils() {
    }

    public static User getAuthenticatedUser(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session == null) {
            return null;
        }
        Object obj = session.getAttribute(SESSION_USER);
        return (obj instanceof User u) ? u : null;
    }

    public static String getOrCreateCsrfToken(HttpSession session) {
        Object existing = session.getAttribute(SESSION_CSRF);
        if (existing instanceof String token && !token.isBlank()) {
            return token;
        }
        byte[] bytes = new byte[24];
        SECURE_RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        session.setAttribute(SESSION_CSRF, token);
        return token;
    }

    public static boolean isValidCsrfToken(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session == null) {
            return false;
        }
        Object expectedObj = session.getAttribute(SESSION_CSRF);
        if (!(expectedObj instanceof String expected) || expected.isBlank()) {
            return false;
        }
        String actual = req.getParameter("_csrf");
        if (actual == null || actual.isBlank()) {
            actual = req.getHeader("X-CSRF-Token");
        }
        return expected.equals(actual);
    }

    public static void setFlashSuccess(HttpServletRequest req, String message) {
        req.getSession(true).setAttribute(FLASH_SUCCESS, message);
    }

    public static void setFlashError(HttpServletRequest req, String message) {
        req.getSession(true).setAttribute(FLASH_ERROR, message);
    }

    public static void moveFlashToRequest(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session == null) {
            return;
        }
        Object ok = session.getAttribute(FLASH_SUCCESS);
        if (ok != null) {
            req.setAttribute(FLASH_SUCCESS, ok);
            session.removeAttribute(FLASH_SUCCESS);
        }
        Object err = session.getAttribute(FLASH_ERROR);
        if (err != null) {
            req.setAttribute(FLASH_ERROR, err);
            session.removeAttribute(FLASH_ERROR);
        }
    }

    public static int parsePositiveInt(String raw, int fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            int val = Integer.parseInt(raw.trim());
            return val > 0 ? val : fallback;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public static String dashboardPathForRole(UserRole role) {
        if (role == null) {
            return "/login";
        }
        return switch (role) {
            case ADMIN -> "/admin/dashboard";
            case QUIZ_CREATOR -> "/creator/dashboard";
            case PARTICIPANT -> "/participant/dashboard";
        };
    }

    public static void forward(HttpServletRequest req, HttpServletResponse resp, String jspPath)
            throws ServletException, IOException {
        moveFlashToRequest(req);
        req.getRequestDispatcher(jspPath).forward(req, resp);
    }

    public static void sendErrorPage(HttpServletRequest req, HttpServletResponse resp, int status, String title, String message)
            throws ServletException, IOException {
        resp.setStatus(status);
        req.setAttribute("errorStatus", status);
        req.setAttribute("errorTitle", title);
        req.setAttribute("errorMessage", message);
        req.getRequestDispatcher("/WEB-INF/views/error/error.jsp").forward(req, resp);
    }

    /**
     * Converts exceptions into safe user-facing messages without leaking SQL or stack traces.
     */
    public static String toSafeErrorMessage(Throwable ex) {
        if (ex == null) {
            return "An unexpected error occurred. Please try again.";
        }
        if (ex instanceof ValidationException || ex instanceof SecurityException) {
            return ex.getMessage();
        }
        if (ex instanceof DatabaseException) {
            return "A database operation could not be completed. Please verify your input and try again.";
        }
        if (ex instanceof QuizPlatformException || ex instanceof IllegalArgumentException) {
            return ex.getMessage();
        }
        return "An unexpected error occurred while processing your request.";
    }

    public static String getClientIp(HttpServletRequest req) {
        String fwd = req.getHeader("X-Forwarded-For");
        if (fwd != null && !fwd.isBlank()) {
            return fwd.split(",")[0].trim();
        }
        return req.getRemoteAddr();
    }

    public static Map<Integer, String> buildUserNameMap() {
        Map<Integer, String> map = new HashMap<>();
        for (User u : ServiceRegistry.userService().getAllUsers()) {
            map.put(u.getId(), u.getName());
        }
        return map;
    }

    public static Map<Integer, Integer> buildQuestionCountMap(List<Quiz> quizzes) {
        Map<Integer, Integer> map = new HashMap<>();
        var quizService = ServiceRegistry.quizService();
        for (Quiz q : quizzes) {
            map.put(q.getId(), quizService.getQuestionCountByQuizId(q.getId()));
        }
        return map;
    }

    public static Map<Integer, String> buildQuizTitleMap(List<Quiz> quizzes, List<QuizAttempt> attempts) {
        Map<Integer, String> map = new HashMap<>();
        if (quizzes != null) {
            for (Quiz q : quizzes) {
                map.put(q.getId(), q.getTitle());
            }
        }
        if (attempts != null) {
            var quizService = ServiceRegistry.quizService();
            for (QuizAttempt a : attempts) {
                if (!map.containsKey(a.getQuizId())) {
                    Quiz q = quizService.getQuizById(a.getQuizId());
                    map.put(a.getQuizId(), q != null ? q.getTitle() : ("Quiz #" + a.getQuizId()));
                }
            }
        }
        return map;
    }
}
