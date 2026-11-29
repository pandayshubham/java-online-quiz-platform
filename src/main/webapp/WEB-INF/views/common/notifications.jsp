<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Notifications"/>
<c:set var="activeNav" value="notifications"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="page-header">
    <div>
        <h1>Notifications</h1>
        <p>System alerts for quiz approvals, completed attempts, reminders, and messages.</p>
    </div>
    <div class="btn-group">
        <c:if test="${not empty notifications}">
            <form method="post" action="${pageContext.request.contextPath}/notifications" style="margin:0;">
                <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                <input type="hidden" name="action" value="markAllRead">
                <button type="submit" class="btn btn-outline">Mark All Read</button>
            </form>
        </c:if>
        <a href="${pageContext.request.contextPath}/dashboard" class="btn btn-primary">Back to Dashboard</a>
    </div>
</div>

<div class="card">
    <c:choose>
        <c:when test="${empty notifications}">
            <div class="empty-state">You have no notifications yet.</div>
        </c:when>
        <c:otherwise>
            <div class="table-wrap">
                <table>
                    <thead>
                    <tr>
                        <th>Status</th>
                        <th>Title</th>
                        <th>Details</th>
                        <th>Actions</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="n" items="${notifications}">
                        <tr>
                            <td>
                                <span class="badge ${n.read ? 'badge-muted' : 'badge-primary'}">
                                    <c:out value="${n.read ? 'READ' : 'UNREAD'}"/>
                                </span>
                            </td>
                            <td><strong><c:out value="${n.title}"/></strong></td>
                            <td><c:out value="${n.message}"/></td>
                            <td>
                                <div class="btn-group">
                                    <c:if test="${!n.read}">
                                        <form method="post" action="${pageContext.request.contextPath}/notifications" style="margin:0;">
                                            <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                                            <input type="hidden" name="action" value="markRead">
                                            <input type="hidden" name="notificationId" value="${n.id}">
                                            <button type="submit" class="btn btn-sm btn-outline">Mark Read</button>
                                        </form>
                                    </c:if>
                                    <form method="post" action="${pageContext.request.contextPath}/notifications" style="margin:0;">
                                        <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                                        <input type="hidden" name="action" value="delete">
                                        <input type="hidden" name="notificationId" value="${n.id}">
                                        <button type="submit" class="btn btn-sm btn-danger">Delete</button>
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
