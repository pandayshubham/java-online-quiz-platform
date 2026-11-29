<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="User Management"/>
<c:set var="activeNav" value="users"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="page-header">
    <div>
        <h1>User Management</h1>
        <p>Create, edit, search, filter, and manage account access across all roles.</p>
    </div>
    <a href="${pageContext.request.contextPath}/admin/dashboard" class="btn btn-outline">Back to Overview</a>
</div>

<div class="card">
    <div class="card-header">
        <h2 class="card-title"><c:out value="${editUser != null ? 'Edit User #' += editUser.id : 'Create New User'}"/></h2>
        <c:if test="${editUser != null}">
            <a href="${pageContext.request.contextPath}/admin/users" class="btn btn-sm btn-outline">Cancel Edit</a>
        </c:if>
    </div>
    <form method="post" action="${pageContext.request.contextPath}/admin/users">
        <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
        <input type="hidden" name="action" value="${editUser != null ? 'update' : 'create'}">
        <c:if test="${editUser != null}">
            <input type="hidden" name="userId" value="${editUser.id}">
        </c:if>

        <div class="form-grid">
            <div class="form-group">
                <label for="uName">Full Name</label>
                <input id="uName" name="name" type="text" class="form-control" required
                       value="<c:out value='${editUser != null ? editUser.name : ""}'/>">
            </div>
            <div class="form-group">
                <label for="uEmail">Email Address</label>
                <input id="uEmail" name="email" type="email" class="form-control" required
                       value="<c:out value='${editUser != null ? editUser.email : ""}'/>">
            </div>
            <div class="form-group">
                <label for="uPass">Password <c:out value="${editUser != null ? '(leave blank to keep)' : '(min 6 chars)'}"/></label>
                <input id="uPass" name="password" type="password" class="form-control"
                       <c:if test="${editUser == null}">required minlength="6"</c:if>>
            </div>
            <div class="form-group">
                <label for="uRole">Role</label>
                <select id="uRole" name="role" class="form-control">
                    <c:forEach var="r" items="${roles}">
                        <option value="${r}" <c:if test="${editUser != null && editUser.role == r}">selected</c:if>>
                            <c:out value="${r}"/>
                        </option>
                    </c:forEach>
                </select>
            </div>
        </div>

        <div class="btn-group" style="justify-content:space-between; margin-top:8px;">
            <label class="checkbox-row">
                <input type="checkbox" name="active" value="true"
                       <c:if test="${editUser == null || editUser.active}">checked</c:if>>
                Account Active
            </label>
            <button type="submit" class="btn btn-primary">
                <c:out value="${editUser != null ? 'Save User Changes' : 'Create User'}"/>
            </button>
        </div>
    </form>
</div>

<div class="card">
    <form method="get" action="${pageContext.request.contextPath}/admin/users" class="form-grid" style="align-items:end; margin-bottom:18px;">
        <div class="form-group" style="margin:0;">
            <label for="filterQ">Search Name or Email</label>
            <input id="filterQ" name="q" type="text" class="form-control" placeholder="Search..." value="<c:out value='${filterQ}'/>">
        </div>
        <div class="form-group" style="margin:0;">
            <label for="filterRole">Role</label>
            <select id="filterRole" name="role" class="form-control">
                <option value="ALL" ${filterRole == 'ALL' ? 'selected' : ''}>All Roles</option>
                <c:forEach var="r" items="${roles}">
                    <option value="${r}" ${filterRole == r.name() ? 'selected' : ''}><c:out value="${r}"/></option>
                </c:forEach>
            </select>
        </div>
        <div class="form-group" style="margin:0;">
            <label for="filterActive">Status</label>
            <select id="filterActive" name="active" class="form-control">
                <option value="ALL" ${filterActive == 'ALL' ? 'selected' : ''}>All Statuses</option>
                <option value="true" ${filterActive == 'true' ? 'selected' : ''}>Active</option>
                <option value="false" ${filterActive == 'false' ? 'selected' : ''}>Inactive</option>
            </select>
        </div>
        <div class="btn-group">
            <button type="submit" class="btn btn-primary">Apply Filter</button>
            <a href="${pageContext.request.contextPath}/admin/users" class="btn btn-outline">Reset</a>
        </div>
    </form>

    <div class="table-wrap">
        <table>
            <thead>
            <tr>
                <th>ID</th>
                <th>Name</th>
                <th>Email</th>
                <th>Role</th>
                <th>Status</th>
                <th>Actions</th>
            </tr>
            </thead>
            <tbody>
            <c:forEach var="u" items="${users}">
                <tr>
                    <td>#<c:out value="${u.id}"/></td>
                    <td><strong><c:out value="${u.name}"/></strong></td>
                    <td><c:out value="${u.email}"/></td>
                    <td><span class="badge badge-primary"><c:out value="${u.role}"/></span></td>
                    <td>
                        <span class="badge ${u.active ? 'badge-success' : 'badge-danger'}">
                            <c:out value="${u.active ? 'ACTIVE' : 'INACTIVE'}"/>
                        </span>
                    </td>
                    <td>
                        <div class="btn-group">
                            <a href="${pageContext.request.contextPath}/admin/users?editId=${u.id}" class="btn btn-sm btn-outline">Edit</a>
                            <c:if test="${u.id != currentUser.id}">
                                <form method="post" action="${pageContext.request.contextPath}/admin/users" style="margin:0;">
                                    <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                                    <input type="hidden" name="action" value="toggleStatus">
                                    <input type="hidden" name="userId" value="${u.id}">
                                    <input type="hidden" name="active" value="${!u.active}">
                                    <button type="submit" class="btn btn-sm ${u.active ? 'btn-warning' : 'btn-success'}">
                                        <c:out value="${u.active ? 'Deactivate' : 'Activate'}"/>
                                    </button>
                                </form>
                                <form method="post" action="${pageContext.request.contextPath}/admin/users" style="margin:0;">
                                    <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                                    <input type="hidden" name="action" value="delete">
                                    <input type="hidden" name="userId" value="${u.id}">
                                    <button type="submit" class="btn btn-sm btn-danger"
                                            data-confirm="Delete user account ${fn:escapeXml(u.email)}?">Delete</button>
                                </form>
                            </c:if>
                        </div>
                    </td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
