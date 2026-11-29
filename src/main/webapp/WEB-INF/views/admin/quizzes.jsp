<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Quiz Governance"/>
<c:set var="activeNav" value="quizzes"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="page-header">
    <div>
        <h1>Quiz Governance</h1>
        <p>Approve, reject, or audit quizzes created across the platform.</p>
    </div>
    <a href="${pageContext.request.contextPath}/admin/dashboard" class="btn btn-outline">Back to Overview</a>
</div>

<div class="card">
    <div class="btn-group" style="margin-bottom:18px;">
        <a href="${pageContext.request.contextPath}/admin/quizzes?status=ALL"
           class="btn btn-sm ${filterStatus == 'ALL' ? 'btn-primary' : 'btn-outline'}">All</a>
        <c:forEach var="st" items="${statuses}">
            <a href="${pageContext.request.contextPath}/admin/quizzes?status=${st}"
               class="btn btn-sm ${filterStatus == st.name() ? 'btn-primary' : 'btn-outline'}">
                <c:out value="${st}"/>
            </a>
        </c:forEach>
    </div>

    <c:choose>
        <c:when test="${empty quizzes}">
            <div class="empty-state">No quizzes match the selected status filter.</div>
        </c:when>
        <c:otherwise>
            <div class="table-wrap">
                <table>
                    <thead>
                    <tr>
                        <th>ID</th>
                        <th>Title &amp; Description</th>
                        <th>Creator</th>
                        <th>Questions</th>
                        <th>Duration</th>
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
                            <td><c:out value="${creatorNames[q.creatorId]}"/></td>
                            <td><c:out value="${questionCounts[q.id]}"/></td>
                            <td><c:out value="${q.durationMinutes}"/> min</td>
                            <td>
                                <span class="badge ${q.status == 'APPROVED' ? 'badge-success' : (q.status == 'PENDING_APPROVAL' ? 'badge-warning' : (q.status == 'REJECTED' ? 'badge-danger' : 'badge-muted'))}">
                                    <c:out value="${q.status}"/>
                                </span>
                            </td>
                            <td>
                                <div class="btn-group">
                                    <c:if test="${q.status != 'APPROVED'}">
                                        <form method="post" action="${pageContext.request.contextPath}/admin/quizzes" style="margin:0;">
                                            <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                                            <input type="hidden" name="quizId" value="${q.id}">
                                            <input type="hidden" name="action" value="approve">
                                            <button type="submit" class="btn btn-sm btn-success">Approve</button>
                                        </form>
                                    </c:if>
                                    <c:if test="${q.status != 'REJECTED'}">
                                        <form method="post" action="${pageContext.request.contextPath}/admin/quizzes" style="margin:0;">
                                            <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                                            <input type="hidden" name="quizId" value="${q.id}">
                                            <input type="hidden" name="action" value="reject">
                                            <button type="submit" class="btn btn-sm btn-warning">Reject</button>
                                        </form>
                                    </c:if>
                                    <form method="post" action="${pageContext.request.contextPath}/admin/quizzes" style="margin:0;">
                                        <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                                        <input type="hidden" name="quizId" value="${q.id}">
                                        <input type="hidden" name="action" value="delete">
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
