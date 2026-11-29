<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="My Quizzes"/>
<c:set var="activeNav" value="quizzes"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="page-header">
    <div>
        <h1>My Quizzes</h1>
        <p>Create quizzes, manage questions &amp; options, submit for approval, and review analytics.</p>
    </div>
    <a href="${pageContext.request.contextPath}/creator/quizzes?action=new" class="btn btn-primary">+ Create New Quiz</a>
</div>

<div class="card">
    <c:choose>
        <c:when test="${empty quizzes}">
            <div class="empty-state">No quizzes authored yet. Create your first quiz to get started!</div>
        </c:when>
        <c:otherwise>
            <div class="table-wrap">
                <table>
                    <thead>
                    <tr>
                        <th>ID</th>
                        <th>Quiz</th>
                        <th>Duration</th>
                        <th>Questions</th>
                        <th>Attempts</th>
                        <th>Status</th>
                        <th>Actions</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="q" items="${quizzes}">
                        <tr>
                            <td>#<c:out value="${q.id}"/></td>
                            <td>
                                <strong><c:out value="${q.title}"/></strong>
                                <div style="font-size:0.8rem; color:var(--text-muted);"><c:out value="${q.description}"/></div>
                            </td>
                            <td><c:out value="${q.durationMinutes}"/> min</td>
                            <td><c:out value="${questionCounts[q.id]}"/></td>
                            <td><c:out value="${attemptCounts[q.id]}"/></td>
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
                                    <c:if test="${q.status == 'DRAFT' || q.status == 'REJECTED'}">
                                        <form method="post" action="${pageContext.request.contextPath}/creator/quizzes" style="margin:0;">
                                            <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                                            <input type="hidden" name="action" value="submit">
                                            <input type="hidden" name="quizId" value="${q.id}">
                                            <button type="submit" class="btn btn-sm btn-success">Submit for Approval</button>
                                        </form>
                                    </c:if>
                                    <form method="post" action="${pageContext.request.contextPath}/creator/quizzes" style="margin:0;">
                                        <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                                        <input type="hidden" name="action" value="delete">
                                        <input type="hidden" name="quizId" value="${q.id}">
                                        <button type="submit" class="btn btn-sm btn-danger"
                                                data-confirm="Delete quiz '${fn:escapeXml(q.title)}'?">Delete</button>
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

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
