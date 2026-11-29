<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="System Settings"/>
<c:set var="activeNav" value="settings"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="page-header">
    <div>
        <h1>System Settings</h1>
        <p>Configure global quiz limits, attempt rules, and platform feature flags.</p>
    </div>
    <a href="${pageContext.request.contextPath}/admin/dashboard" class="btn btn-outline">Back to Overview</a>
</div>

<div class="card">
    <form method="post" action="${pageContext.request.contextPath}/admin/settings">
        <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">

        <h2 class="card-title" style="margin-bottom:14px;">Quiz Policy &amp; Limits</h2>
        <div class="form-grid">
            <div class="form-group">
                <label for="default_quiz_duration">Default Quiz Duration (minutes)</label>
                <input id="default_quiz_duration" name="default_quiz_duration" type="number" min="1" class="form-control" required
                       value="<c:out value="${settingsMap['default_quiz_duration'] != null ? settingsMap['default_quiz_duration'].settingValue : '15'}"/>">
            </div>
            <div class="form-group">
                <label for="maximum_quiz_duration">Maximum Quiz Duration (minutes)</label>
                <input id="maximum_quiz_duration" name="maximum_quiz_duration" type="number" min="1" class="form-control" required
                       value="<c:out value="${settingsMap['maximum_quiz_duration'] != null ? settingsMap['maximum_quiz_duration'].settingValue : '180'}"/>">
            </div>
            <div class="form-group">
                <label for="maximum_attempts">Maximum Attempts per Quiz</label>
                <input id="maximum_attempts" name="maximum_attempts" type="number" min="1" class="form-control" required
                       value="<c:out value="${settingsMap['maximum_attempts'] != null ? settingsMap['maximum_attempts'].settingValue : '3'}"/>">
            </div>
        </div>

        <h2 class="card-title" style="margin:20px 0 12px;">Feature Toggles</h2>
        <div class="form-grid">
            <label class="checkbox-row">
                <input type="checkbox" name="quiz_attempts_enabled" value="true"
                       <c:if test="${settingsMap['quiz_attempts_enabled'].settingValue == 'true'}">checked</c:if>>
                Enable New Quiz Attempts
            </label>
            <label class="checkbox-row">
                <input type="checkbox" name="leaderboard_enabled" value="true"
                       <c:if test="${settingsMap['leaderboard_enabled'].settingValue == 'true'}">checked</c:if>>
                Enable Public Leaderboard
            </label>
            <label class="checkbox-row">
                <input type="checkbox" name="reminders_enabled" value="true"
                       <c:if test="${settingsMap['reminders_enabled'].settingValue == 'true'}">checked</c:if>>
                Enable Quiz Reminders
            </label>
            <label class="checkbox-row">
                <input type="checkbox" name="messaging_enabled" value="true"
                       <c:if test="${settingsMap['messaging_enabled'].settingValue == 'true'}">checked</c:if>>
                Enable Direct Messaging
            </label>
            <label class="checkbox-row">
                <input type="checkbox" name="notifications_enabled" value="true"
                       <c:if test="${settingsMap['notifications_enabled'].settingValue == 'true'}">checked</c:if>>
                Enable In-App Notifications
            </label>
        </div>

        <div style="margin-top:22px;">
            <button type="submit" class="btn btn-primary">Save Settings</button>
        </div>
    </form>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
