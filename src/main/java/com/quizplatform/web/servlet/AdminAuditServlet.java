package com.quizplatform.web.servlet;

import com.quizplatform.model.AuditLog;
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
 * Admin Security Audit & Exam Integrity Console controller.
 * Displays real-time audit logs, failed login attempts, blocked RBAC violations,
 * and tab-switch exam integrity alerts.
 */
@WebServlet(name = "AdminAuditServlet", urlPatterns = {"/admin/audit-logs"})
public class AdminAuditServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String severity = req.getParameter("severity");
        String actionType = req.getParameter("actionType");
        String query = req.getParameter("q");

        var auditService = ServiceRegistry.auditService();
        List<AuditLog> logs = auditService.searchLogs(severity, actionType, query, 100);

        req.setAttribute("logs", logs);
        req.setAttribute("filterSeverity", severity != null && !severity.isBlank() ? severity : "ALL");
        req.setAttribute("filterAction", actionType != null && !actionType.isBlank() ? actionType : "ALL");
        req.setAttribute("filterQ", query != null ? query : "");

        req.setAttribute("totalEvents", auditService.getTotalCount());
        req.setAttribute("alertCount", auditService.getCountBySeverity("ALERT"));
        req.setAttribute("warningCount", auditService.getCountBySeverity("WARNING"));
        req.setAttribute("tabSwitchCount", auditService.getCountByActionType("TAB_SWITCH_WARNING"));
        req.setAttribute("failedLoginCount", auditService.getCountByActionType("LOGIN_FAILED"));

        WebAppUtils.forward(req, resp, "/WEB-INF/views/admin/audit-logs.jsp");
    }
}
