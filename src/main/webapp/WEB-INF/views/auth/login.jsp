<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Sign In — QuizForge</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/styles.css">
</head>
<body>
<div class="auth-wrapper">
    <div class="auth-card">
        <div class="auth-brand">
            <span class="brand-mark">QF</span>
            <div>
                <h1 style="margin:0; font-size:1.35rem;">QuizForge</h1>
                <div style="font-size:0.84rem; color:var(--text-muted);">Java Online Quiz Platform</div>
            </div>
        </div>

        <c:if test="${not empty flashSuccess}">
            <div class="alert alert-success"><c:out value="${flashSuccess}"/></div>
        </c:if>
        <c:if test="${not empty flashError}">
            <div class="alert alert-danger"><c:out value="${flashError}"/></div>
        </c:if>
        <c:if test="${not empty error}">
            <div class="alert alert-danger"><c:out value="${error}"/></div>
        </c:if>

        <form method="post" action="${pageContext.request.contextPath}/login">
            <div class="form-group">
                <label for="email">Email Address</label>
                <input id="email" name="email" type="email" class="form-control" required
                       placeholder="you@quizplatform.com"
                       value="<c:out value='${enteredEmail}'/>">
            </div>

            <div class="form-group">
                <label for="password">Password</label>
                <input id="password" name="password" type="password" class="form-control" required
                       placeholder="Enter your password">
            </div>

            <button type="submit" class="btn btn-primary" style="width:100%; margin-top:6px;">
                Sign In to Portal
            </button>
        </form>

        <p style="text-align:center; margin:18px 0 0; font-size:0.88rem; color:var(--text-muted);">
            New student? <a href="${pageContext.request.contextPath}/register">Create a Participant Account</a>
        </p>

        <div class="demo-box">
            <strong>Seeded Demo Accounts:</strong><br>
            Admin: <code>admin@quizplatform.com</code> / <code>admin123</code><br>
            Creator: <code>creator1@quizplatform.com</code> / <code>creator123</code><br>
            Student: <code>student1@quizplatform.com</code> / <code>student123</code>
        </div>
    </div>
</div>
</body>
</html>
