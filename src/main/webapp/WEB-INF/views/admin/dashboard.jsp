<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Admin Console"/>
<c:set var="activeNav" value="dashboard"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="page-header">
    <div>
        <h1>Administrator Console</h1>
        <p>Live platform overview, pending quiz approvals, and user/attempt telemetry.</p>
    </div>
    <div class="btn-group">
        <a href="${pageContext.request.contextPath}/admin/users" class="btn btn-primary">Manage Users</a>
        <a href="${pageContext.request.contextPath}/admin/quizzes" class="btn btn-outline">Review Quizzes</a>
        <a href="${pageContext.request.contextPath}/admin/settings" class="btn btn-outline">System Settings</a>
        <a href="${pageContext.request.contextPath}/admin/audit-logs" class="btn btn-outline">
            Audit Logs
            <c:if test="${auditAlertCount != null && auditAlertCount > 0}">
                <span class="badge badge-danger"><c:out value="${auditAlertCount}"/></span>
            </c:if>
        </a>
    </div>
</div>

<div class="kpi-grid">
    <div class="kpi-card">
        <div class="kpi-label">Total Users</div>
        <div class="kpi-value"><c:out value="${totalUsers}"/></div>
        <div class="kpi-sub"><c:out value="${activeUsers}"/> active &bull; <c:out value="${inactiveUsers}"/> inactive</div>
    </div>
    <div class="kpi-card">
        <div class="kpi-label">Roles Breakdown</div>
        <div class="kpi-value"><c:out value="${participantCount}"/></div>
        <div class="kpi-sub">Participants &bull; <c:out value="${creatorCount}"/> creators &bull; <c:out value="${adminCount}"/> admins</div>
    </div>
    <div class="kpi-card">
        <div class="kpi-label">Total Quiz Attempts</div>
        <div class="kpi-value"><c:out value="${platformSummary.totalQuizAttempts}"/></div>
        <div class="kpi-sub"><c:out value="${platformSummary.completedAttempts}"/> completed &bull; <c:out value="${platformSummary.timeExpiredAttempts}"/> expired</div>
    </div>
    <div class="kpi-card">
        <div class="kpi-label">Platform Avg Score</div>
        <div class="kpi-value"><c:out value="${platformSummary.averagePlatformScore}"/></div>
        <div class="kpi-sub"><c:out value="${platformSummary.totalQuizQuestions}"/> questions &bull; <c:out value="${platformSummary.totalAnswers}"/> answers</div>
    </div>
</div>

<div class="card">
    <div class="card-header">
        <h2 class="card-title">Pending Quiz Approvals (<c:out value="${pendingQuizzes.size()}"/>)</h2>
        <a href="${pageContext.request.contextPath}/admin/quizzes?status=PENDING_APPROVAL" class="btn btn-sm btn-outline">View All Quizzes</a>
    </div>

    <c:choose>
        <c:when test="${empty pendingQuizzes}">
            <div class="empty-state">No quizzes are currently waiting for approval.</div>
        </c:when>
        <c:otherwise>
            <div class="table-wrap">
                <table>
                    <thead>
                    <tr>
                        <th>ID</th>
                        <th>Quiz Title</th>
                        <th>Creator</th>
                        <th>Questions</th>
                        <th>Duration</th>
                        <th>Actions</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="q" items="${pendingQuizzes}">
                        <tr>
                            <td>#<c:out value="${q.id}"/></td>
                            <td>
                                <strong><c:out value="${q.title}"/></strong>
                                <div style="font-size:0.8rem; color:var(--text-muted);"><c:out value="${q.description}"/></div>
                            </td>
                            <td><c:out value="${userNames[q.creatorId]}"/></td>
                            <td><c:out value="${questionCounts[q.id]}"/></td>
                            <td><c:out value="${q.durationMinutes}"/> min</td>
                            <td>
                                <div class="btn-group">
                                    <form method="post" action="${pageContext.request.contextPath}/admin/quizzes" style="margin:0;">
                                        <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                                        <input type="hidden" name="quizId" value="${q.id}">
                                        <input type="hidden" name="action" value="approve">
                                        <input type="hidden" name="redirect" value="/admin/dashboard">
                                        <button type="submit" class="btn btn-sm btn-success">Approve</button>
                                    </form>
                                    <form method="post" action="${pageContext.request.contextPath}/admin/quizzes" style="margin:0;">
                                        <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                                        <input type="hidden" name="quizId" value="${q.id}">
                                        <input type="hidden" name="action" value="reject">
                                        <input type="hidden" name="redirect" value="/admin/dashboard">
                                        <button type="submit" class="btn btn-sm btn-danger">Reject</button>
                                    </form>
                                </div>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</div>

<div class="card">
    <div class="card-header">
        <h2 class="card-title">Recent Platform Attempts</h2>
    </div>
    <c:choose>
        <c:when test="${empty recentAttempts}">
            <div class="empty-state">No quiz attempts have been recorded yet.</div>
        </c:when>
        <c:otherwise>
            <div class="table-wrap">
                <table>
                    <thead>
                    <tr>
                        <th>Attempt</th>
                        <th>Participant</th>
                        <th>Quiz</th>
                        <th>Score</th>
                        <th>Percentage</th>
                        <th>Status</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="att" items="${recentAttempts}">
                        <tr>
                            <td>#<c:out value="${att.id}"/></td>
                            <td><c:out value="${userNames[att.participantId]}"/></td>
                            <td><c:out value="${quizTitles[att.quizId]}"/></td>
                            <td><c:out value="${att.score}"/> / <c:out value="${att.totalQuestions}"/></td>
                            <td><strong><c:out value="${att.percentage}"/>%</strong></td>
                            <td>
                                <span class="badge ${att.status == 'COMPLETED' ? 'badge-success' : (att.status == 'TIME_EXPIRED' ? 'badge-warning' : 'badge-info')}">
                                    <c:out value="${att.status}"/>
                                </span>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
