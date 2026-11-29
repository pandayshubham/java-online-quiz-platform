<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="${quiz.title}"/>
<c:set var="activeNav" value="dashboard"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="exam-topbar">
    <div>
        <strong style="font-size:1.1rem;"><c:out value="${quiz.title}"/></strong>
        <div style="font-size:0.82rem; color:var(--text-muted);" id="examProgressLabel">
            Question 1 of <c:out value="${questions.size()}"/>
        </div>
    </div>

    <div style="flex:1; max-width:280px; min-width:160px;">
        <div style="display:flex; justify-content:space-between; font-size:0.78rem; color:var(--text-muted); margin-bottom:4px;">
            <span>Progress</span>
            <span id="answeredCountLabel">0 / <c:out value="${questions.size()}"/> answered</span>
        </div>
        <div class="progress-track">
            <div class="progress-fill" id="examProgressBar" style="width:0%;"></div>
        </div>
    </div>

    <div style="display:flex; align-items:center; gap:12px;">
        <div>
            <div style="font-size:0.72rem; text-transform:uppercase; color:var(--text-muted); font-weight:700;">Time Left</div>
            <div class="timer-pill" id="examTimer">--:--</div>
        </div>
    </div>
</div>

<div id="integrityWarningBanner" class="integrity-banner"
     style="display:${integrityWarnings > 0 ? 'block' : 'none'};">
    Exam Integrity Notice: Tab switching or window focus loss was recorded
    (<span id="integrityWarningCount"><c:out value="${integrityWarnings}"/></span> event(s) logged for this attempt).
    Please stay on this page until you submit.
</div>

<form id="quizTakeForm"
      method="post"
      action="${pageContext.request.contextPath}/quiz/submit"
      data-attempt-id="${attempt.id}"
      data-remaining-seconds="${remainingSeconds}"
      data-save-url="${pageContext.request.contextPath}/quiz/save-progress"
      data-integrity-url="${pageContext.request.contextPath}/quiz/integrity-event"
      data-csrf="<c:out value='${csrfToken}'/>">
    <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
    <input type="hidden" name="attemptId" value="${attempt.id}">
    <input type="hidden" name="timeExpired" id="timeExpiredInput" value="false">

    <div class="exam-layout">
        <aside class="card" style="margin-bottom:0;">
            <h2 class="card-title" style="font-size:0.95rem;">Question Palette</h2>
            <p style="font-size:0.78rem; color:var(--text-muted); margin:4px 0 0;">Click any number to jump directly.</p>
            <div class="palette-grid">
                <c:forEach var="q" items="${questions}" varStatus="st">
                    <button type="button" class="palette-btn" data-index="${st.index}">
                        <c:out value="${st.index + 1}"/>
                    </button>
                </c:forEach>
            </div>
            <hr style="border:none; border-top:1px solid var(--border); margin:16px 0;">
            <button type="submit" id="submitQuizBtn" class="btn btn-success" style="width:100%;">
                Submit Quiz
            </button>
        </aside>

        <section>
            <c:forEach var="q" items="${questions}" varStatus="st">
                <c:set var="savedOptId" value="${savedAnswers[q.id]}"/>
                <div class="card question-slide" data-question-id="${q.id}" style="${st.index == 0 ? '' : 'display:none;'}">
                    <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:10px;">
                        <span class="badge badge-primary">Question <c:out value="${st.index + 1}"/> of <c:out value="${questions.size()}"/></span>
                    </div>
                    <h2 style="margin:0 0 18px; font-size:1.18rem; line-height:1.45;">
                        <c:out value="${q.questionText}"/>
                    </h2>

                    <div>
                        <c:forEach var="opt" items="${optionsMap[q.id]}">
                            <label class="option-choice ${savedOptId != null && savedOptId == opt.id ? 'selected' : ''}">
                                <input type="radio"
                                       name="q_${q.id}"
                                       value="${opt.id}"
                                       data-question-id="${q.id}"
                                       <c:if test="${savedOptId != null && savedOptId == opt.id}">checked</c:if>>
                                <span>
                                    <strong><c:out value="${opt.optionLabel}"/>.</strong>
                                    <c:out value="${opt.optionText}"/>
                                </span>
                            </label>
                        </c:forEach>
                    </div>
                </div>
            </c:forEach>

            <div class="card" style="display:flex; justify-content:space-between; align-items:center; gap:12px;">
                <button type="button" id="prevQuestionBtn" class="btn btn-outline">&larr; Previous</button>
                <span style="font-size:0.82rem; color:var(--text-muted);">Answers auto-save to your session</span>
                <button type="button" id="nextQuestionBtn" class="btn btn-primary">Next &rarr;</button>
            </div>
        </section>
    </div>
</form>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
