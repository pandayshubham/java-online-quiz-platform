<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Register — QuizForge</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/styles.css">
</head>
<body>
<div class="auth-wrapper">
    <div class="auth-card">
        <div class="auth-brand">
            <span class="brand-mark">QF</span>
            <div>
                <h1 style="margin:0; font-size:1.35rem;">Create Account</h1>
                <div style="font-size:0.84rem; color:var(--text-muted);">Join QuizForge as a Participant</div>
            </div>
        </div>

        <c:if test="${not empty error}">
            <div class="alert alert-danger"><c:out value="${error}"/></div>
        </c:if>

        <form method="post" action="${pageContext.request.contextPath}/register">
            <div class="form-group">
                <label for="name">Full Name</label>
                <input id="name" name="name" type="text" class="form-control" required minlength="2" maxlength="100"
                       placeholder="Jane Doe" value="<c:out value='${enteredName}'/>">
            </div>

            <div class="form-group">
                <label for="email">Email Address</label>
                <input id="email" name="email" type="email" class="form-control" required
                       placeholder="jane@example.com" value="<c:out value='${enteredEmail}'/>">
            </div>

            <div class="form-group">
                <label for="password">Password (min 6 characters)</label>
                <input id="password" name="password" type="password" class="form-control" required minlength="6">
            </div>

            <div class="form-group">
                <label for="confirmPassword">Confirm Password</label>
                <input id="confirmPassword" name="confirmPassword" type="password" class="form-control" required minlength="6">
            </div>

            <button type="submit" class="btn btn-primary" style="width:100%;">
                Register Participant Account
            </button>
        </form>

        <p style="text-align:center; margin:16px 0 0; font-size:0.88rem; color:var(--text-muted);">
            Already registered? <a href="${pageContext.request.contextPath}/login">Back to Sign In</a>
        </p>
    </div>
</div>
</body>
</html>
