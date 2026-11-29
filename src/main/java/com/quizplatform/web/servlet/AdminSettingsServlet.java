package com.quizplatform.web.servlet;

import com.quizplatform.model.SystemSetting;
import com.quizplatform.web.util.ServiceRegistry;
import com.quizplatform.web.util.WebAppUtils;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Admin system settings controller: reads and updates platform configuration flags
 * and numeric rules through SystemSettingsService.
 */
@WebServlet(name = "AdminSettingsServlet", urlPatterns = {"/admin/settings"})
public class AdminSettingsServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        List<SystemSetting> settings = ServiceRegistry.settingsService().getAllSettings();
        Map<String, SystemSetting> settingsMap = new LinkedHashMap<>();
        for (SystemSetting s : settings) {
            settingsMap.put(s.getSettingKey(), s);
        }
        req.setAttribute("settingsList", settings);
        req.setAttribute("settingsMap", settingsMap);
        WebAppUtils.forward(req, resp, "/WEB-INF/views/admin/settings.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            int defaultDuration = WebAppUtils.parsePositiveInt(req.getParameter("default_quiz_duration"), -1);
            int maxDuration = WebAppUtils.parsePositiveInt(req.getParameter("maximum_quiz_duration"), -1);
            int maxAttempts = WebAppUtils.parsePositiveInt(req.getParameter("maximum_attempts"), -1);

            if (defaultDuration <= 0 || maxDuration <= 0 || maxAttempts <= 0) {
                throw new IllegalArgumentException("Duration and attempt limits must be positive integers.");
            }
            if (defaultDuration > maxDuration) {
                throw new IllegalArgumentException("Default quiz duration cannot exceed maximum quiz duration.");
            }

            Map<String, String> updates = new LinkedHashMap<>();
            updates.put("default_quiz_duration", String.valueOf(defaultDuration));
            updates.put("maximum_quiz_duration", String.valueOf(maxDuration));
            updates.put("maximum_attempts", String.valueOf(maxAttempts));
            updates.put("leaderboard_enabled", String.valueOf(isChecked(req, "leaderboard_enabled")));
            updates.put("reminders_enabled", String.valueOf(isChecked(req, "reminders_enabled")));
            updates.put("quiz_attempts_enabled", String.valueOf(isChecked(req, "quiz_attempts_enabled")));
            updates.put("messaging_enabled", String.valueOf(isChecked(req, "messaging_enabled")));
            updates.put("notifications_enabled", String.valueOf(isChecked(req, "notifications_enabled")));

            ServiceRegistry.settingsService().updateSettings(updates);
            ServiceRegistry.auditService().recordEvent(
                    WebAppUtils.getAuthenticatedUser(req), null, null,
                    "SETTINGS_UPDATED", "SystemSettings",
                    "Updated global quiz limits and feature toggles",
                    WebAppUtils.getClientIp(req), "INFO");
            WebAppUtils.setFlashSuccess(req, "System settings saved successfully.");
        } catch (Exception ex) {
            WebAppUtils.setFlashError(req, WebAppUtils.toSafeErrorMessage(ex));
        }
        resp.sendRedirect(req.getContextPath() + "/admin/settings");
    }

    private boolean isChecked(HttpServletRequest req, String paramName) {
        String val = req.getParameter(paramName);
        return "true".equalsIgnoreCase(val) || "on".equalsIgnoreCase(val);
    }
}
