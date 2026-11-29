<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="${isEdit ? 'Edit Quiz' : 'Create Quiz'}"/>
<c:set var="activeNav" value="quizzes"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="page-header">
    <div>
        <h1><c:out value="${isEdit ? 'Edit Quiz Details' : 'Create New Quiz'}"/></h1>
        <p>Configure quiz title, description, and time limit (1 – <c:out value="${maxDuration}"/> minutes).</p>
    </div>
    <a href="${pageContext.request.contextPath}/creator/quizzes" class="btn btn-outline">Back to My Quizzes</a>
</div>

<div class="card" style="max-width:720px;">
    <form method="post" action="${pageContext.request.contextPath}/creator/quizzes">
        <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
        <input type="hidden" name="action" value="${isEdit ? 'update' : 'create'}">
        <c:if test="${isEdit}">
            <input type="hidden" name="quizId" value="${quiz.id}">
        </c:if>

        <div class="form-group">
            <label for="qTitle">Quiz Title</label>
            <input id="qTitle" name="title" type="text" class="form-control" required maxlength="200"
                   placeholder="e.g., Java Concurrency & Streams Assessment"
                   value="<c:out value='${quiz.title}'/>">
        </div>

        <div class="form-group">
            <label for="qDesc">Description &amp; Topics Covered</label>
            <textarea id="qDesc" name="description" class="form-control"
                      placeholder="Summarize what students should know before starting..."><c:out value="${quiz.description}"/></textarea>
        </div>

        <div class="form-group" style="max-width:260px;">
            <label for="qDuration">Duration (minutes)</label>
            <input id="qDuration" name="durationMinutes" type="number" min="1" max="${maxDuration}" class="form-control" required
                   value="<c:out value='${quiz.durationMinutes}'/>">
        </div>

        <div class="btn-group" style="margin-top:18px;">
            <button type="submit" class="btn btn-primary">
                <c:out value="${isEdit ? 'Save Changes' : 'Create Quiz & Add Questions'}"/>
            </button>
            <a href="${pageContext.request.contextPath}/creator/quizzes" class="btn btn-outline">Cancel</a>
        </div>
    </form>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
