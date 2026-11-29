<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Quiz Reminders"/>
<c:set var="activeNav" value="reminders"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="page-header">
    <div>
        <h1>Quiz Reminders</h1>
        <p>Schedule study reminders for upcoming quizzes and receive automatic alerts.</p>
    </div>
    <a href="${pageContext.request.contextPath}/participant/dashboard" class="btn btn-outline">Back to Quizzes</a>
</div>

<c:choose>
    <c:when test="${remindersDisabled}">
        <div class="alert alert-info">Quiz reminders are currently disabled by the administrator.</div>
    </c:when>
    <c:otherwise>
        <div class="card" style="max-width:700px;">
            <h2 class="card-title" style="margin-bottom:14px;">Schedule New Reminder</h2>
            <form method="post" action="${pageContext.request.contextPath}/participant/reminders">
                <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                <input type="hidden" name="action" value="create">
                <div class="form-grid">
                    <div class="form-group">
                        <label for="remQuiz">Select Quiz</label>
                        <select id="remQuiz" name="quizId" class="form-control" required>
                            <c:forEach var="qz" items="${quizzes}">
                                <option value="${qz.id}"><c:out value="${qz.title}"/></option>
                            </c:forEach>
                        </select>
                    </div>
                    <div class="form-group">
                        <label for="remTime">Reminder Date &amp; Time</label>
                        <input id="remTime" name="reminderTime" type="datetime-local" class="form-control" required>
                    </div>
                </div>
                <button type="submit" class="btn btn-primary">Schedule Reminder</button>
            </form>
        </div>

        <div class="card">
            <h2 class="card-title" style="margin-bottom:14px;">My Scheduled Reminders</h2>
            <c:choose>
                <c:when test="${empty reminders}">
                    <div class="empty-state">You have no reminders scheduled.</div>
                </c:when>
                <c:otherwise>
                    <div class="table-wrap">
                        <table>
                            <thead>
                            <tr>
                                <th>Quiz</th>
                                <th>Scheduled For</th>
                                <th>Status</th>
                                <th>Action</th>
                            </tr>
                            </thead>
                            <tbody>
                            <c:forEach var="r" items="${reminders}">
                                <tr>
                                    <td><strong><c:out value="${quizTitles[r.quizId] != null ? quizTitles[r.quizId] : 'Quiz #' += r.quizId}"/></strong></td>
                                    <td><c:out value="${r.reminderTime}"/></td>
                                    <td>
                                        <span class="badge ${r.reminderStatus == 'SENT' ? 'badge-success' : (r.reminderStatus == 'PENDING' ? 'badge-warning' : 'badge-muted')}">
                                            <c:out value="${r.reminderStatus}"/>
                                        </span>
                                    </td>
                                    <td>
                                        <c:if test="${r.reminderStatus == 'PENDING'}">
                                            <form method="post" action="${pageContext.request.contextPath}/participant/reminders" style="margin:0;">
                                                <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                                                <input type="hidden" name="action" value="cancel">
                                                <input type="hidden" name="reminderId" value="${r.id}">
                                                <button type="submit" class="btn btn-sm btn-danger">Cancel</button>
                                            </form>
                                        </c:if>
                                    </td>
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
