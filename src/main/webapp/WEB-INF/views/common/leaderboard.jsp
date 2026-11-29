<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Leaderboard"/>
<c:set var="activeNav" value="leaderboard"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="page-header">
    <div>
        <h1>Platform Leaderboard</h1>
        <p>Live rankings calculated from completed and auto-submitted quiz attempts.</p>
    </div>
    <a href="${pageContext.request.contextPath}/dashboard" class="btn btn-outline">Back to Dashboard</a>
</div>

<c:choose>
    <c:when test="${leaderboardDisabled}">
        <div class="alert alert-info">The public leaderboard is currently disabled by the administrator.</div>
    </c:when>
    <c:otherwise>
        <div class="card">
            <div class="card-header">
                <h2 class="card-title">Global Championship Standings</h2>
            </div>
            <c:choose>
                <c:when test="${empty globalEntries}">
                    <div class="empty-state">No completed attempts yet. Complete a quiz to appear on the leaderboard!</div>
                </c:when>
                <c:otherwise>
                    <div class="table-wrap">
                        <table>
                            <thead>
                            <tr>
                                <th>Rank</th>
                                <th>Participant</th>
                                <th>Quizzes Completed</th>
                                <th>Total Score</th>
                                <th>Avg Percentage</th>
                            </tr>
                            </thead>
                            <tbody>
                            <c:forEach var="e" items="${globalEntries}">
                                <tr>
                                    <td><strong>#<c:out value="${e.rank}"/></strong></td>
                                    <td>
                                        <strong><c:out value="${e.participantName}"/></strong>
                                        <c:if test="${e.participantId == currentUser.id}">
                                            <span class="badge badge-primary">You</span>
                                        </c:if>
                                    </td>
                                    <td><c:out value="${e.quizzesCompleted}"/></td>
                                    <td><strong><c:out value="${e.totalScore}"/></strong></td>
                                    <td><c:out value="${e.averagePercentage}"/>%</td>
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
                <h2 class="card-title">
                    Quiz Rankings
                    <c:if test="${selectedQuiz != null}"> — <c:out value="${selectedQuiz.title}"/></c:if>
                </h2>
                <form method="get" action="${pageContext.request.contextPath}/leaderboard" class="btn-group" style="margin:0;">
                    <select name="quizId" class="form-control" style="width:auto; min-width:220px;">
                        <c:forEach var="qz" items="${quizzes}">
                            <option value="${qz.id}" ${selectedQuiz != null && selectedQuiz.id == qz.id ? 'selected' : ''}>
                                <c:out value="${qz.title}"/>
                            </option>
                        </c:forEach>
                    </select>
                    <button type="submit" class="btn btn-sm btn-primary">View Quiz</button>
                </form>
            </div>
            <c:choose>
                <c:when test="${empty quizEntries}">
                    <div class="empty-state">No completed attempts recorded for this quiz yet.</div>
                </c:when>
                <c:otherwise>
                    <div class="table-wrap">
                        <table>
                            <thead>
                            <tr>
                                <th>Rank</th>
                                <th>Participant</th>
                                <th>Score</th>
                                <th>Percentage</th>
                            </tr>
                            </thead>
                            <tbody>
                            <c:forEach var="qe" items="${quizEntries}">
                                <tr>
                                    <td><strong>#<c:out value="${qe.rank}"/></strong></td>
                                    <td><c:out value="${qe.participantName}"/></td>
                                    <td><c:out value="${qe.score}"/> / <c:out value="${qe.totalQuestions}"/></td>
                                    <td><strong><c:out value="${qe.percentage}"/>%</strong></td>
                                </tr>
                            </c:forEach>
                            </tbody>
                        </table>
                    </div>
                </c:otherwise>
            </c:choose>
        </div>
    </c:otherwise>
</c:choose>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
