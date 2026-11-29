<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Error — QuizForge</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/styles.css">
</head>
<body>
<div class="auth-wrapper">
    <div class="auth-card" style="text-align:center;">
        <div class="badge badge-danger" style="margin-bottom:12px;">
            HTTP <c:out value="${errorStatus != null ? errorStatus : pageContext.errorData.statusCode}"/>
        </div>
        <h1 style="margin:0 0 8px; font-size:1.5rem;">
            <c:out value="${errorTitle != null ? errorTitle : 'Request Could Not Be Completed'}"/>
        </h1>
        <p style="color:var(--text-muted); margin-bottom:24px;">
            <c:out value="${errorMessage != null ? errorMessage : 'The page you requested could not be accessed or does not exist.'}"/>
        </p>
        <div class="btn-group" style="justify-content:center;">
            <a href="${pageContext.request.contextPath}/dashboard" class="btn btn-primary">Return to Dashboard</a>
            <a href="${pageContext.request.contextPath}/login" class="btn btn-outline">Sign In Page</a>
        </div>
    </div>
</div>
</body>
</html>
