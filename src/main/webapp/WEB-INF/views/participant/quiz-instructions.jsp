<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Quiz Instructions"/>
<c:set var="activeNav" value="dashboard"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="page-header">
    <div>
        <h1><c:out value="${quiz.title}"/></h1>
        <p>Created by <c:out value="${creatorName}"/></p>
    </div>
    <a href="${pageContext.request.contextPath}/participant/dashboard" class="btn btn-outline">Back to Quizzes</a>
</div>

<div class="card" style="max-width:760px; margin:0 auto;">
    <h2 class="card-title" style="margin-bottom:10px;">Quiz Overview &amp; Instructions</h2>
    <p style="color:var(--text-muted); margin-top:0;"><c:out value="${quiz.description}"/></p>

    <div class="kpi-grid" style="margin:18px 0;">
        <div class="kpi-card">
            <div class="kpi-label">Questions</div>
            <div class="kpi-value"><c:out value="${questionCount}"/></div>
        </div>
        <div class="kpi-card">
            <div class="kpi-label">Time Limit</div>
            <div class="kpi-value"><c:out value="${quiz.durationMinutes}"/> min</div>
        </div>
        <div class="kpi-card">
            <div class="kpi-label">Attempts Used</div>
            <div class="kpi-value"><c:out value="${finishedAttempts}"/> / <c:out value="${maxAttempts}"/></div>
        </div>
    </div>

    <div class="alert alert-info">
        <strong>Exam Rules:</strong>
        <ul style="margin:8px 0 0; padding-left:20px;">
            <li>The countdown timer is enforced on the server from the moment your attempt starts.</li>
            <li>Your selected answers are saved automatically as you navigate between questions.</li>
            <li>When the timer reaches <code>00:00</code>, your quiz is submitted and graded automatically.</li>
            <li>Each quiz attempt can only be submitted once; duplicate submissions are blocked.</li>
        </ul>
    </div>

    <div class="btn-group" style="margin-top:20px;">
        <c:choose>
            <c:when test="${activeAttempt != null}">
                <a href="${pageContext.request.contextPath}/quiz/take?attemptId=${activeAttempt.id}" class="btn btn-warning">
                    Resume Active Attempt (#<c:out value="${activeAttempt.id}"/>)
                </a>
            </c:when>
            <c:when test="${canStart}">
                <form method="post" action="${pageContext.request.contextPath}/quiz/start" style="margin:0;">
                    <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                    <input type="hidden" name="quizId" value="${quiz.id}">
                    <button type="submit" class="btn btn-primary">Begin Quiz Now</button>
                </form>
            </c:when>
            <c:otherwise>
                <span class="badge badge-danger">You cannot start a new attempt for this quiz right now.</span>
            </c:otherwise>
        </c:choose>
        <a href="${pageContext.request.contextPath}/participant/dashboard" class="btn btn-outline">Cancel</a>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
