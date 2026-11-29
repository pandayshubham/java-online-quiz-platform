<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Participant Dashboard"/>
<c:set var="activeNav" value="dashboard"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="page-header">
    <div>
        <h1>Student Quiz Portal</h1>
        <p>Browse approved quizzes, resume active attempts, and track your accuracy.</p>
    </div>
    <div class="btn-group">
        <a href="${pageContext.request.contextPath}/participant/history" class="btn btn-outline">History &amp; Analytics</a>
        <c:if test="${leaderboardEnabled}">
            <a href="${pageContext.request.contextPath}/leaderboard" class="btn btn-primary">Leaderboard</a>
        </c:if>
    </div>
</div>

<c:if test="${!attemptsEnabled}">
    <div class="alert alert-info">New quiz attempts are currently paused by the administrator.</div>
</c:if>

<div class="kpi-grid">
    <div class="kpi-card">
        <div class="kpi-label">Total Attempts</div>
        <div class="kpi-value"><c:out value="${summary.totalAttempts}"/></div>
        <div class="kpi-sub"><c:out value="${summary.completedAttempts}"/> completed &bull; <c:out value="${summary.timeExpiredAttempts}"/> expired</div>
    </div>
    <div class="kpi-card">
        <div class="kpi-label">Average Accuracy</div>
        <div class="kpi-value"><c:out value="${summary.averagePercentage}"/>%</div>
        <div class="kpi-sub">Avg score: <c:out value="${summary.averageScore}"/></div>
    </div>
    <div class="kpi-card">
        <div class="kpi-label">Best Score</div>
        <div class="kpi-value"><c:out value="${summary.bestScore}"/></div>
        <div class="kpi-sub"><c:out value="${summary.totalCorrectAnswers}"/> correct answers total</div>
    </div>
    <div class="kpi-card">
        <div class="kpi-label">Questions Answered</div>
        <div class="kpi-value"><c:out value="${summary.totalQuestionsAnswered}"/></div>
        <div class="kpi-sub"><c:out value="${summary.totalIncorrectAnswers}"/> incorrect &bull; <c:out value="${summary.totalUnansweredQuestions}"/> skipped</div>
    </div>
</div>

<%@ include file="/WEB-INF/views/participant/recommendations.jspf" %>

<div class="card">
    <div class="card-header">
        <h2 class="card-title">Available Quizzes</h2>
        <span class="badge badge-info">Max <c:out value="${maxAttempts}"/> attempts per quiz</span>
    </div>
    <c:choose>
        <c:when test="${empty availableQuizzes}">
            <div class="empty-state">No approved quizzes are available right now. Check back soon!</div>
        </c:when>
        <c:otherwise>
            <div class="card-grid">
                <c:forEach var="q" items="${availableQuizzes}">
                    <c:set var="qCount" value="${questionCounts[q.id]}"/>
                    <c:set var="activeAtt" value="${activeAttempts[q.id]}"/>
                    <c:set var="usedAttempts" value="${completedCounts[q.id]}"/>
                    <div class="quiz-card">
                        <div>
                            <div style="display:flex; justify-content:space-between; align-items:flex-start; gap:8px;">
                                <h3 style="margin:0 0 6px; font-size:1.08rem;"><c:out value="${q.title}"/></h3>
                                <c:if test="${activeAtt != null}">
                                    <span class="badge badge-warning">In Progress</span>
                                </c:if>
                            </div>
                            <p style="margin:0 0 12px; font-size:0.88rem; color:var(--text-muted);">
                                <c:out value="${q.description}"/>
                            </p>
                            <div class="quiz-meta">
                                <span>By <strong><c:out value="${creatorNames[q.creatorId]}"/></strong></span>
                                <span><c:out value="${qCount}"/> questions</span>
                                <span><c:out value="${q.durationMinutes}"/> min</span>
                                <span>Attempts: <c:out value="${usedAttempts}"/>/<c:out value="${maxAttempts}"/></span>
                            </div>
                        </div>
                        <div class="btn-group">
                            <c:choose>
                                <c:when test="${activeAtt != null}">
                                    <a href="${pageContext.request.contextPath}/quiz/take?attemptId=${activeAtt.id}" class="btn btn-warning" style="width:100%;">
                                        Resume Active Attempt
                                    </a>
                                </c:when>
                                <c:when test="${!attemptsEnabled || qCount == 0 || usedAttempts >= maxAttempts}">
                                    <button type="button" class="btn btn-outline" disabled style="width:100%; opacity:0.65; cursor:not-allowed;">
                                        <c:out value="${usedAttempts >= maxAttempts ? 'Attempt Limit Reached' : (qCount == 0 ? 'No Questions Yet' : 'Attempts Paused')}"/>
                                    </button>
                                </c:when>
                                <c:otherwise>
                                    <a href="${pageContext.request.contextPath}/quiz/instructions?quizId=${q.id}" class="btn btn-primary" style="width:100%;">
                                        Start Quiz
                                    </a>
                                </c:otherwise>
                            </c:choose>
                        </div>
                    </div>
                </c:forEach>
            </div>
        </c:otherwise>
    </c:choose>
</div>

<div class="card">
    <div class="card-header">
        <h2 class="card-title">Recent Attempts</h2>
        <a href="${pageContext.request.contextPath}/participant/history" class="btn btn-sm btn-outline">View Full History</a>
    </div>
    <c:choose>
        <c:when test="${empty recentAttempts}">
            <div class="empty-state">You have not attempted any quizzes yet.</div>
        </c:when>
        <c:otherwise>
            <div class="table-wrap">
                <table>
                    <thead>
                    <tr>
                        <th>Quiz</th>
                        <th>Score</th>
                        <th>Percentage</th>
                        <th>Status</th>
                        <th>Action</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="att" items="${recentAttempts}">
                        <tr>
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
                                        <a href="${pageContext.request.contextPath}/quiz/result?attemptId=${att.id}" class="btn btn-sm btn-outline">View Result</a>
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
