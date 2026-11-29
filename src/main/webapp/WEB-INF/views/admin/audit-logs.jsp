<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Security Audit &amp; Integrity Logs"/>
<c:set var="activeNav" value="audit"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="page-header">
    <div>
        <h1>Security Audit &amp; Exam Integrity Console</h1>
        <p>Live monitoring of authentication events, blocked unauthorized access, quiz lifecycle, and exam tab-switch alerts.</p>
    </div>
    <a href="${pageContext.request.contextPath}/admin/dashboard" class="btn btn-outline">Back to Overview</a>
</div>

<div class="kpi-grid">
    <div class="kpi-card">
        <div class="kpi-label">Total Logged Events</div>
        <div class="kpi-value"><c:out value="${totalEvents}"/></div>
        <div class="kpi-sub">Recorded in MySQL audit trail</div>
    </div>
    <div class="kpi-card">
        <div class="kpi-label">Security Alerts</div>
        <div class="kpi-value" style="color:var(--danger);"><c:out value="${alertCount}"/></div>
        <div class="kpi-sub">RBAC blocks, CSRF, duplicate &amp; integrity</div>
    </div>
    <div class="kpi-card">
        <div class="kpi-label">Tab-Switch Signals</div>
        <div class="kpi-value" style="color:var(--warning);"><c:out value="${tabSwitchCount}"/></div>
        <div class="kpi-sub">Exam integrity focus warnings</div>
    </div>
    <div class="kpi-card">
        <div class="kpi-label">Failed Logins</div>
        <div class="kpi-value"><c:out value="${failedLoginCount}"/></div>
        <div class="kpi-sub"><c:out value="${warningCount}"/> total warnings</div>
    </div>
</div>

<div class="card">
    <form method="get" action="${pageContext.request.contextPath}/admin/audit-logs" class="form-grid" style="align-items:end; margin-bottom:18px;">
        <div class="form-group" style="margin:0;">
            <label for="auditQ">Search User / Target / Details</label>
            <input id="auditQ" name="q" type="text" class="form-control" placeholder="Search email, Attempt #..." value="<c:out value='${filterQ}'/>">
        </div>
        <div class="form-group" style="margin:0;">
            <label for="auditSeverity">Severity</label>
            <select id="auditSeverity" name="severity" class="form-control">
                <option value="ALL" ${filterSeverity == 'ALL' ? 'selected' : ''}>All Severities</option>
                <option value="ALERT" ${filterSeverity == 'ALERT' ? 'selected' : ''}>ALERT</option>
                <option value="WARNING" ${filterSeverity == 'WARNING' ? 'selected' : ''}>WARNING</option>
                <option value="INFO" ${filterSeverity == 'INFO' ? 'selected' : ''}>INFO</option>
            </select>
        </div>
        <div class="form-group" style="margin:0;">
            <label for="auditAction">Action Type</label>
            <select id="auditAction" name="actionType" class="form-control">
                <option value="ALL" ${filterAction == 'ALL' ? 'selected' : ''}>All Actions</option>
                <option value="TAB_SWITCH_WARNING" ${filterAction == 'TAB_SWITCH_WARNING' ? 'selected' : ''}>TAB_SWITCH_WARNING</option>
                <option value="UNAUTHORIZED_ACCESS_BLOCKED" ${filterAction == 'UNAUTHORIZED_ACCESS_BLOCKED' ? 'selected' : ''}>UNAUTHORIZED_ACCESS_BLOCKED</option>
                <option value="DUPLICATE_SUBMIT_BLOCKED" ${filterAction == 'DUPLICATE_SUBMIT_BLOCKED' ? 'selected' : ''}>DUPLICATE_SUBMIT_BLOCKED</option>
                <option value="LOGIN_FAILED" ${filterAction == 'LOGIN_FAILED' ? 'selected' : ''}>LOGIN_FAILED</option>
                <option value="LOGIN_SUCCESS" ${filterAction == 'LOGIN_SUCCESS' ? 'selected' : ''}>LOGIN_SUCCESS</option>
                <option value="ATTEMPT_STARTED" ${filterAction == 'ATTEMPT_STARTED' ? 'selected' : ''}>ATTEMPT_STARTED</option>
                <option value="ATTEMPT_SUBMITTED" ${filterAction == 'ATTEMPT_SUBMITTED' ? 'selected' : ''}>ATTEMPT_SUBMITTED</option>
                <option value="ATTEMPT_AUTO_SUBMITTED" ${filterAction == 'ATTEMPT_AUTO_SUBMITTED' ? 'selected' : ''}>ATTEMPT_AUTO_SUBMITTED</option>
                <option value="QUIZ_APPROVED" ${filterAction == 'QUIZ_APPROVED' ? 'selected' : ''}>QUIZ_APPROVED</option>
            </select>
        </div>
        <div class="btn-group">
            <button type="submit" class="btn btn-primary">Filter Logs</button>
            <a href="${pageContext.request.contextPath}/admin/audit-logs" class="btn btn-outline">Reset</a>
        </div>
    </form>

    <c:choose>
        <c:when test="${empty logs}">
            <div class="empty-state">No audit log entries match your filter.</div>
        </c:when>
        <c:otherwise>
            <div class="table-wrap">
                <table>
                    <thead>
                    <tr>
                        <th>ID</th>
                        <th>Severity</th>
                        <th>Action</th>
                        <th>Actor</th>
                        <th>Target</th>
                        <th>Details</th>
                        <th>IP</th>
                        <th>Timestamp</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="log" items="${logs}">
                        <tr>
                            <td>#<c:out value="${log.id}"/></td>
                            <td>
                                <span class="badge ${log.severity == 'ALERT' ? 'badge-danger' : (log.severity == 'WARNING' ? 'badge-warning' : 'badge-info')}">
                                    <c:out value="${log.severity}"/>
                                </span>
                            </td>
                            <td><code><c:out value="${log.actionType}"/></code></td>
                            <td>
                                <c:out value="${log.userEmail != null ? log.userEmail : 'System'}"/>
                                <div style="font-size:0.75rem; color:var(--text-muted);"><c:out value="${log.userRole}"/></div>
                            </td>
                            <td><c:out value="${log.targetEntity}"/></td>
                            <td><c:out value="${log.details}"/></td>
                            <td><c:out value="${log.ipAddress}"/></td>
                            <td style="white-space:nowrap;"><c:out value="${log.createdAt}"/></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
