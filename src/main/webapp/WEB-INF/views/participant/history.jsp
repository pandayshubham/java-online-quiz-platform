<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Attempt History & Analytics"/>
<c:set var="activeNav" value="history"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="page-header">
    <div>
        <h1>Attempt History &amp; Performance Analytics</h1>
        <p>Review your quiz-by-quiz accuracy, past scores, and export CSV reports.</p>
    </div>
    <div class="btn-group">
        <c:if test="${not empty attempts}">
            <a href="${pageContext.request.contextPath}/participant/export-csv" class="btn btn-outline">Export CSV Report</a>
        </c:if>
        <a href="${pageContext.request.contextPath}/participant/dashboard" class="btn btn-primary">Browse Quizzes</a>
    </div>
</div>

<div class="kpi-grid">
    <div class="kpi-card">
        <div class="kpi-label">Total Attempts</div>
        <div class="kpi-value"><c:out value="${summary.totalAttempts}"/></div>
        <div class="kpi-sub"><c:out value="${summary.completedAttempts}"/> completed</div>
    </div>
    <div class="kpi-card">
        <div class="kpi-label">Average Accuracy</div>
        <div class="kpi-value"><c:out value="${summary.averagePercentage}"/>%</div>
        <div class="kpi-sub">Avg score: <c:out value="${summary.averageScore}"/></div>
    </div>
    <div class="kpi-card">
        <div class="kpi-label">Best Score</div>
        <div class="kpi-value"><c:out value="${summary.bestScore}"/></div>
        <div class="kpi-sub"><c:out value="${summary.totalCorrectAnswers}"/> correct answers</div>
    </div>
    <div class="kpi-card">
        <div class="kpi-label">Time Expired</div>
        <div class="kpi-value"><c:out value="${summary.timeExpiredAttempts}"/></div>
        <div class="kpi-sub">Auto-submitted attempts</div>
    </div>
</div>

<c:if test="${not empty trendAttempts}">
    <div class="card">
        <div class="card-header">
            <h2 class="card-title">Recent Accuracy Trend (Chronological)</h2>
            <span class="badge badge-info">Last <c:out value="${trendAttempts.size()}"/> completed attempt(s)</span>
        </div>
        <div class="trend-bars">
            <c:forEach var="ta" items="${trendAttempts}">
                <div class="trend-col">
                    <div style="font-size:0.78rem; font-weight:700;"><c:out value="${ta.percentage}"/>%</div>
                    <div class="trend-bar-track">
                        <div class="trend-bar-fill" style="height:${ta.percentage}%; background:${ta.percentage >= 75 ? '#059669' : (ta.percentage >= 50 ? '#4f46e5' : '#dc2626')};"></div>
                    </div>
                    <div style="font-size:0.75rem; color:var(--text-muted);">#<c:out value="${ta.id}"/></div>
                </div>
            </c:forEach>
        </div>
    </div>
</c:if>

<%@ include file="/WEB-INF/views/participant/recommendations.jspf" %>

<div class="card">
    <h2 class="card-title" style="margin-bottom:14px;">Quiz-by-Quiz Performance Summary</h2>
    <c:choose>
        <c:when test="${empty quizBreakdown}">
            <div class="empty-state">Complete a quiz to see per-quiz performance analytics.</div>
        </c:when>
        <c:otherwise>
            <div class="table-wrap">
                <table>
                    <thead>
                    <tr>
                        <th>Quiz</th>
                        <th>Attempts</th>
                        <th>Best Score</th>
                        <th>Average Score</th>
                        <th>Highest %</th>
                        <th>Latest Status</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="qb" items="${quizBreakdown}">
                        <tr>
                            <td><strong><c:out value="${qb.quizTitle}"/></strong></td>
                            <td><c:out value="${qb.attemptsCount}"/></td>
                            <td><c:out value="${qb.bestScore}"/></td>
                            <td><c:out value="${qb.averageScore}"/></td>
                            <td style="min-width:140px;">
                                <strong><c:out value="${qb.highestPercentage}"/>%</strong>
                                <div class="progress-track" style="margin-top:4px;">
                                    <div class="progress-fill" style="width:${qb.highestPercentage}%;"></div>
                                </div>
                            </td>
                            <td><span class="badge badge-info"><c:out value="${qb.latestStatus}"/></span></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</div>

<div class="card">
    <h2 class="card-title" style="margin-bottom:14px;">All Quiz Attempts</h2>
    <c:choose>
        <c:when test="${empty attempts}">
            <div class="empty-state">No quiz attempts recorded yet.</div>
        </c:when>
        <c:otherwise>
            <div class="table-wrap">
                <table>
                    <thead>
                    <tr>
                        <th>Attempt ID</th>
                        <th>Quiz</th>
                        <th>Score</th>
                        <th>Accuracy</th>
                        <th>Status</th>
                        <th>Action</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="att" items="${attempts}">
                        <tr>
                            <td>#<c:out value="${att.id}"/></td>
                            <td><strong><c:out value="${quizTitles[att.quizId]}"/></strong></td>
                            <td><c:out value="${att.score}"/> / <c:out value="${att.totalQuestions}"/></td>
                            <td><strong><c:out value="${att.percentage}"/>%</strong></td>
                            <td>
                                <span class="badge ${att.status == 'COMPLETED' ? 'badge-success' : (att.status == 'TIME_EXPIRED' ? 'badge-warning' : 'badge-info')}">
                                    <c:out value="${att.status}"/>
                                </span>
                            </td>
                            <td>
                                <c:choose>
                                    <c:when test="${att.status == 'IN_PROGRESS'}">
                                        <a href="${pageContext.request.contextPath}/quiz/take?attemptId=${att.id}" class="btn btn-sm btn-warning">Resume</a>
                                    </c:when>
                                    <c:otherwise>
                                        <a href="${pageContext.request.contextPath}/quiz/result?attemptId=${att.id}" class="btn btn-sm btn-outline">Review Answers</a>
                                    </c:otherwise>
                                </c:choose>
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
