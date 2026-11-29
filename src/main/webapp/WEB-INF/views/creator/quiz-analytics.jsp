<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Quiz Analytics"/>
<c:set var="activeNav" value="quizzes"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="page-header">
    <div>
        <h1>Quiz Analytics: <c:out value="${quizSummary.quizTitle}"/></h1>
        <p>Attempt statistics, question difficulty &amp; accuracy breakdown, and participant scores.</p>
    </div>
    <a href="${pageContext.request.contextPath}/creator/quizzes" class="btn btn-outline">Back to My Quizzes</a>
</div>

<div class="kpi-grid">
    <div class="kpi-card">
        <div class="kpi-label">Total Attempts</div>
        <div class="kpi-value"><c:out value="${quizSummary.totalAttempts}"/></div>
        <div class="kpi-sub"><c:out value="${quizSummary.completedAttempts}"/> completed &bull; <c:out value="${quizSummary.timeExpiredAttempts}"/> expired</div>
    </div>
    <div class="kpi-card">
        <div class="kpi-label">Average Score</div>
        <div class="kpi-value"><c:out value="${quizSummary.averageScore}"/></div>
        <div class="kpi-sub"><c:out value="${quizSummary.averagePercentage}"/>% average accuracy</div>
    </div>
    <div class="kpi-card">
        <div class="kpi-label">Highest Score</div>
        <div class="kpi-value"><c:out value="${quizSummary.highestScore}"/></div>
        <div class="kpi-sub">Best recorded score</div>
    </div>
    <div class="kpi-card">
        <div class="kpi-label">Lowest Score</div>
        <div class="kpi-value"><c:out value="${quizSummary.lowestScore}"/></div>
        <div class="kpi-sub">Lowest completed score</div>
    </div>
</div>

<div class="card">
    <h2 class="card-title" style="margin-bottom:14px;">Question Difficulty &amp; Accuracy Breakdown</h2>
    <c:choose>
        <c:when test="${empty quizSummary.questionAnalytics}">
            <div class="empty-state">No questions found for this quiz.</div>
        </c:when>
        <c:otherwise>
            <div class="trend-bars" style="margin-bottom:16px; border-bottom:1px solid var(--border); padding-bottom:14px;">
                <c:forEach var="qa" items="${quizSummary.questionAnalytics}">
                    <div class="trend-col">
                        <div style="font-size:0.78rem; font-weight:700;"><c:out value="${qa.accuracyPercentage}"/>%</div>
                        <div class="trend-bar-track">
                            <div class="trend-bar-fill" style="height:${qa.accuracyPercentage}%; background:${qa.accuracyPercentage >= 75 ? '#059669' : (qa.accuracyPercentage >= 45 ? '#d97706' : '#dc2626')};"></div>
                        </div>
                        <div style="font-size:0.78rem; color:var(--text-muted); font-weight:600;">Q<c:out value="${qa.questionOrder}"/></div>
                    </div>
                </c:forEach>
            </div>
            <div class="table-wrap">
                <table>
                    <thead>
                    <tr>
                        <th>#</th>
                        <th>Question</th>
                        <th>Difficulty</th>
                        <th>Answered</th>
                        <th>Correct</th>
                        <th>Incorrect</th>
                        <th>Unanswered</th>
                        <th>Accuracy</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="qa" items="${quizSummary.questionAnalytics}">
                        <tr>
                            <td>Q<c:out value="${qa.questionOrder}"/></td>
                            <td><c:out value="${qa.questionText}"/></td>
                            <td>
                                <c:choose>
                                    <c:when test="${qa.timesAnswered == 0}">
                                        <span class="badge badge-muted">NO DATA</span>
                                    </c:when>
                                    <c:when test="${qa.accuracyPercentage >= 75}">
                                        <span class="badge badge-success">EASY</span>
                                    </c:when>
                                    <c:when test="${qa.accuracyPercentage >= 45}">
                                        <span class="badge badge-warning">MEDIUM</span>
                                    </c:when>
                                    <c:otherwise>
                                        <span class="badge badge-danger">HARD</span>
                                    </c:otherwise>
                                </c:choose>
                            </td>
                            <td><c:out value="${qa.timesAnswered}"/></td>
                            <td><span class="badge badge-success"><c:out value="${qa.correctCount}"/></span></td>
                            <td><span class="badge badge-danger"><c:out value="${qa.incorrectCount}"/></span></td>
                            <td><c:out value="${qa.unansweredCount}"/></td>
                            <td style="min-width:140px;">
                                <div style="font-weight:700; margin-bottom:4px;"><c:out value="${qa.accuracyPercentage}"/>%</div>
                                <div class="progress-track">
                                    <div class="progress-fill" style="width:${qa.accuracyPercentage}%;"></div>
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
    <h2 class="card-title" style="margin-bottom:14px;">Participant Attempt Log</h2>
    <c:choose>
        <c:when test="${empty quizAttempts}">
            <div class="empty-state">No participants have attempted this quiz yet.</div>
        </c:when>
        <c:otherwise>
            <div class="table-wrap">
                <table>
                    <thead>
                    <tr>
                        <th>Attempt</th>
                        <th>Participant</th>
                        <th>Score</th>
                        <th>Percentage</th>
                        <th>Status</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="att" items="${quizAttempts}">
                        <tr>
                            <td>#<c:out value="${att.id}"/></td>
                            <td><c:out value="${participantNames[att.participantId]}"/></td>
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
