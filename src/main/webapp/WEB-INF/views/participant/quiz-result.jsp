<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Quiz Result"/>
<c:set var="activeNav" value="history"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="page-header">
    <div>
        <h1>Quiz Result: <c:out value="${detail.quizTitle}"/></h1>
        <p>
            Attempt #<c:out value="${detail.attemptId}"/> &bull;
            Status:
            <span class="badge ${detail.status == 'COMPLETED' ? 'badge-success' : 'badge-warning'}">
                <c:out value="${detail.status}"/>
            </span>
        </p>
    </div>
    <div class="btn-group">
        <a href="${pageContext.request.contextPath}/participant/history" class="btn btn-outline">Attempt History</a>
        <a href="${pageContext.request.contextPath}/participant/dashboard" class="btn btn-primary">Back to Quizzes</a>
    </div>
</div>

<div class="kpi-grid">
    <div class="kpi-card">
        <div class="kpi-label">Final Score</div>
        <div class="kpi-value"><c:out value="${detail.score}"/> / <c:out value="${detail.totalQuestions}"/></div>
        <div class="kpi-sub">Evaluated on server</div>
    </div>
    <div class="kpi-card">
        <div class="kpi-label">Percentage</div>
        <div class="kpi-value"><c:out value="${detail.percentage}"/>%</div>
        <div class="progress-track" style="margin-top:8px;">
            <div class="progress-fill" style="width:${detail.percentage}%;"></div>
        </div>
    </div>
    <div class="kpi-card">
        <div class="kpi-label">Correct Answers</div>
        <div class="kpi-value" style="color:var(--success);"><c:out value="${detail.correctAnswers}"/></div>
        <div class="kpi-sub">Earned full credit</div>
    </div>
    <div class="kpi-card">
        <div class="kpi-label">Incorrect / Skipped</div>
        <div class="kpi-value" style="color:var(--danger);">
            <c:out value="${detail.incorrectAnswers}"/> / <c:out value="${detail.unansweredQuestions}"/>
        </div>
        <div class="kpi-sub">Incorrect &bull; Unanswered</div>
    </div>
</div>

<c:set var="totalQ" value="${detail.totalQuestions > 0 ? detail.totalQuestions : 1}"/>
<c:set var="correctPct" value="${(detail.correctAnswers * 100.0) / totalQ}"/>
<c:set var="incorrectPct" value="${(detail.incorrectAnswers * 100.0) / totalQ}"/>
<div class="card">
    <h2 class="card-title" style="margin-bottom:14px;">Visual Outcome Breakdown</h2>
    <div class="donut-wrap">
        <svg width="140" height="140" viewBox="0 0 36 36" aria-label="Score breakdown chart">
            <circle cx="18" cy="18" r="15.915" fill="transparent" stroke="#e2e8f0" stroke-width="4"/>
            <circle cx="18" cy="18" r="15.915" fill="transparent" stroke="#dc2626" stroke-width="4"
                    stroke-dasharray="${correctPct + incorrectPct} ${100 - (correctPct + incorrectPct)}" stroke-dashoffset="25"/>
            <circle cx="18" cy="18" r="15.915" fill="transparent" stroke="#059669" stroke-width="4"
                    stroke-dasharray="${correctPct} ${100 - correctPct}" stroke-dashoffset="25"/>
            <text x="18" y="19.5" text-anchor="middle" font-size="6.2" font-weight="700" fill="#0f172a">
                <c:out value="${detail.percentage}"/>%
            </text>
        </svg>
        <div class="legend-list">
            <div class="legend-item">
                <span class="legend-dot" style="background:#059669;"></span>
                <span>Correct: <strong><c:out value="${detail.correctAnswers}"/></strong></span>
            </div>
            <div class="legend-item">
                <span class="legend-dot" style="background:#dc2626;"></span>
                <span>Incorrect: <strong><c:out value="${detail.incorrectAnswers}"/></strong></span>
            </div>
            <div class="legend-item">
                <span class="legend-dot" style="background:#cbd5e1;"></span>
                <span>Unanswered: <strong><c:out value="${detail.unansweredQuestions}"/></strong></span>
            </div>
        </div>
    </div>
</div>

<div class="card">
    <h2 class="card-title" style="margin-bottom:14px;">Question-by-Question Review</h2>
    <c:forEach var="qd" items="${detail.questionDetails}">
        <div style="border:1px solid var(--border); border-radius:10px; padding:16px; margin-bottom:12px;">
            <div style="display:flex; justify-content:space-between; align-items:flex-start; gap:12px; flex-wrap:wrap;">
                <strong>Q<c:out value="${qd.questionOrder}"/>. <c:out value="${qd.questionText}"/></strong>
                <span class="badge ${qd.result == 'CORRECT' ? 'badge-success' : (qd.result == 'INCORRECT' ? 'badge-danger' : 'badge-muted')}">
                    <c:out value="${qd.result}"/>
                </span>
            </div>

            <div style="margin-top:10px; font-size:0.9rem; display:grid; gap:4px;">
                <div>
                    <strong>Your Answer:</strong>
                    <c:choose>
                        <c:when test="${qd.result == 'UNANSWERED'}">
                            <span style="color:var(--text-muted);">Unanswered</span>
                        </c:when>
                        <c:otherwise>
                            <c:out value="${qd.selectedOptionLabel}"/>. <c:out value="${qd.selectedOptionText}"/>
                        </c:otherwise>
                    </c:choose>
                </div>
                <div style="color:var(--success);">
                    <strong>Correct Answer:</strong> <c:out value="${qd.correctOptionLabel}"/>. <c:out value="${qd.correctOptionText}"/>
                </div>
                <c:if test="${not empty qd.explanation}">
                    <div style="color:var(--text-muted); margin-top:4px;">
                        <strong>Explanation:</strong> <c:out value="${qd.explanation}"/>
                    </div>
                </c:if>
            </div>
        </div>
    </c:forEach>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
