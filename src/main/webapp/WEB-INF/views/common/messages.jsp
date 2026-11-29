<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Messages"/>
<c:set var="activeNav" value="messages"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="page-header">
    <div>
        <h1>Direct Messages</h1>
        <p>Communicate directly with quiz creators, students, and administrators.</p>
    </div>
    <a href="${pageContext.request.contextPath}/dashboard" class="btn btn-outline">Back to Dashboard</a>
</div>

<c:choose>
    <c:when test="${messagingDisabled}">
        <div class="alert alert-info">Direct messaging is currently disabled by the administrator.</div>
    </c:when>
    <c:otherwise>
        <div class="chat-layout">
            <div class="card">
                <h2 class="card-title" style="margin-bottom:12px;">Contacts</h2>
                <c:choose>
                    <c:when test="${empty contacts}">
                        <div class="empty-state">No contacts available.</div>
                    </c:when>
                    <c:otherwise>
                        <c:forEach var="cUser" items="${contacts}">
                            <a class="contact-item ${partner != null && partner.id == cUser.id ? 'active' : ''}"
                               href="${pageContext.request.contextPath}/messages?partnerId=${cUser.id}">
                                <strong><c:out value="${cUser.name}"/></strong>
                                <div style="font-size:0.78rem; color:var(--text-muted);"><c:out value="${cUser.role}"/></div>
                            </a>
                        </c:forEach>
                    </c:otherwise>
                </c:choose>
            </div>

            <div class="card">
                <c:choose>
                    <c:when test="${partner == null}">
                        <div class="empty-state">Select a contact on the left to start messaging.</div>
                    </c:when>
                    <c:otherwise>
                        <div class="card-header">
                            <h2 class="card-title">Conversation with <c:out value="${partner.name}"/></h2>
                            <span class="badge badge-primary"><c:out value="${partner.role}"/></span>
                        </div>

                        <div class="chat-thread">
                            <c:if test="${empty conversation}">
                                <div class="empty-state">No messages yet. Say hello below!</div>
                            </c:if>
                            <c:forEach var="msg" items="${conversation}">
                                <div class="msg-bubble ${msg.senderId == currentUser.id ? 'msg-mine' : 'msg-theirs'}">
                                    <div><c:out value="${msg.messageText}"/></div>
                                </div>
                            </c:forEach>
                        </div>

                        <form method="post" action="${pageContext.request.contextPath}/messages">
                            <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                            <input type="hidden" name="receiverId" value="${partner.id}">
                            <div class="form-group">
                                <label for="msgText">New Message</label>
                                <textarea id="msgText" name="messageText" class="form-control" required maxlength="2000"
                                          placeholder="Write your message..."></textarea>
                            </div>
                            <button type="submit" class="btn btn-primary">Send Message</button>
                        </form>
                    </c:otherwise>
                </c:choose>
            </div>
        </div>
    </c:otherwise>
</c:choose>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
