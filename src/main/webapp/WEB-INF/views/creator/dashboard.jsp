<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Creator Dashboard"/>
<c:set var="activeNav" value="dashboard"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="page-header">
    <div>
        <h1>Quiz Creator Workspace</h1>
        <p>Author quizzes, build question banks, submit for approval, and inspect participant analytics.</p>
    </div>
    <div class="btn-group">
        <a href="${pageContext.request.contextPath}/creator/quizzes?action=new" class="btn btn-primary">+ Create New Quiz</a>
        <a href="${pageContext.request.contextPath}/creator/quizzes" class="btn btn-outline">Manage All Quizzes</a>
    </div>
</div>

<div class="kpi-grid">
    <div class="kpi-card">
        <div class="kpi-label">My Quizzes</div>
        <div class="kpi-value"><c:out value="${totalQuizzes}"/></div>
        <div class="kpi-sub"><c:out value="${approvedQuizzes}"/> approved &bull; <c:out value="${pendingQuizzes}"/> pending &bull; <c:out value="${draftQuizzes}"/> draft</div>
    </div>
    <div class="kpi-card">
        <div class="kpi-label">Total Questions</div>
        <div class="kpi-value"><c:out value="${totalQuestions}"/></div>
        <div class="kpi-sub">Across all authored quizzes</div>
    </div>
    <div class="kpi-card">
        <div class="kpi-label">Participant Attempts</div>
        <div class="kpi-value"><c:out value="${totalAttempts}"/></div>
        <div class="kpi-sub"><c:out value="${creatorSummary.completedAttempts}"/> completed &bull; <c:out value="${creatorSummary.timeExpiredAttempts}"/> expired</div>
    </div>
    <div class="kpi-card">
        <div class="kpi-label">Average Score %</div>
        <div class="kpi-value"><c:out value="${creatorSummary.averagePercentage}"/>%</div>
        <div class="kpi-sub">High: <c:out value="${creatorSummary.highestPercentage}"/>% &bull; Low: <c:out value="${creatorSummary.lowestPercentage}"/>%</div>
    </div>
</div>

<div class="card">
    <div class="card-header">
        <h2 class="card-title">My Quizzes</h2>
        <a href="${pageContext.request.contextPath}/creator/quizzes?action=new" class="btn btn-sm btn-primary">+ New Quiz</a>
    </div>
    <c:choose>
        <c:when test="${empty quizzes}">
            <div class="empty-state">You haven't created any quizzes yet. Click "Create New Quiz" to begin.</div>
        </c:when>
        <c:otherwise>
            <div class="table-wrap">
                <table>
                    <thead>
                    <tr>
                        <th>Title</th>
                        <th>Duration</th>
                        <th>Questions</th>
                        <th>Status</th>
                        <th>Manage</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="q" items="${quizzes}">
                        <tr>
                            <td><strong><c:out value="${q.title}"/></strong></td>
                            <td><c:out value="${q.durationMinutes}"/> min</td>
                            <td><c:out value="${questionCounts[q.id]}"/></td>
                            <td>
                                <span class="badge ${q.status == 'APPROVED' ? 'badge-success' : (q.status == 'PENDING_APPROVAL' ? 'badge-warning' : (q.status == 'REJECTED' ? 'badge-danger' : 'badge-muted'))}">
                                    <c:out value="${q.status}"/>
                                </span>
                            </td>
                            <td>
                                <div class="btn-group">
                                    <a href="${pageContext.request.contextPath}/creator/questions?quizId=${q.id}" class="btn btn-sm btn-primary">Questions</a>
                                    <a href="${pageContext.request.contextPath}/creator/quizzes?action=edit&id=${q.id}" class="btn btn-sm btn-outline">Edit</a>
                                    <a href="${pageContext.request.contextPath}/creator/quizzes?action=analytics&id=${q.id}" class="btn btn-sm btn-outline">Analytics</a>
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
        <h2 class="card-title">Recent Participant Results</h2>
    </div>
    <c:choose>
        <c:when test="${empty recentAttempts}">
            <div class="empty-state">No participant attempts recorded on your quizzes yet.</div>
        </c:when>
        <c:otherwise>
            <div class="table-wrap">
                <table>
                    <thead>
                    <tr>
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
                            <td><c:out value="${participantNames[att.participantId]}"/></td>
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
