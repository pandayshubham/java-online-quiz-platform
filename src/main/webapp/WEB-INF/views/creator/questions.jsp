<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Manage Questions"/>
<c:set var="activeNav" value="quizzes"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="page-header">
    <div>
        <h1>Questions: <c:out value="${quiz.title}"/></h1>
        <p>Status: <strong><c:out value="${quiz.status}"/></strong> &bull; Duration: <c:out value="${quiz.durationMinutes}"/> min &bull; Total Questions: <c:out value="${questions.size()}"/></p>
    </div>
    <div class="btn-group">
        <c:if test="${(quiz.status == 'DRAFT' || quiz.status == 'REJECTED') && questions.size() > 0}">
            <form method="post" action="${pageContext.request.contextPath}/creator/quizzes" style="margin:0;">
                <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                <input type="hidden" name="action" value="submit">
                <input type="hidden" name="quizId" value="${quiz.id}">
                <button type="submit" class="btn btn-success">Submit Quiz for Approval</button>
            </form>
        </c:if>
        <a href="${pageContext.request.contextPath}/creator/quizzes" class="btn btn-outline">Back to My Quizzes</a>
    </div>
</div>

<div class="card">
    <div class="card-header">
        <h2 class="card-title"><c:out value="${editQuestion != null ? 'Edit Question #' += editQuestion.questionOrder : 'Add New Question'}"/></h2>
        <c:if test="${editQuestion != null}">
            <a href="${pageContext.request.contextPath}/creator/questions?quizId=${quiz.id}" class="btn btn-sm btn-outline">Cancel Edit</a>
        </c:if>
    </div>

    <form method="post" action="${pageContext.request.contextPath}/creator/questions">
        <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
        <input type="hidden" name="quizId" value="${quiz.id}">
        <input type="hidden" name="action" value="${editQuestion != null ? 'update' : 'create'}">
        <c:if test="${editQuestion != null}">
            <input type="hidden" name="questionId" value="${editQuestion.id}">
        </c:if>

        <div class="form-group">
            <label for="questionText">Question Prompt</label>
            <textarea id="questionText" name="questionText" class="form-control" required
                      placeholder="Enter the question text..."><c:out value="${editQuestion != null ? editQuestion.questionText : ''}"/></textarea>
        </div>

        <div class="form-grid">
            <div class="form-group">
                <label for="optionA">Option A</label>
                <input id="optionA" name="optionA" type="text" class="form-control" required
                       value="<c:out value="${optTextByLabel['A']}"/>">
            </div>
            <div class="form-group">
                <label for="optionB">Option B</label>
                <input id="optionB" name="optionB" type="text" class="form-control" required
                       value="<c:out value="${optTextByLabel['B']}"/>">
            </div>
            <div class="form-group">
                <label for="optionC">Option C</label>
                <input id="optionC" name="optionC" type="text" class="form-control" required
                       value="<c:out value="${optTextByLabel['C']}"/>">
            </div>
            <div class="form-group">
                <label for="optionD">Option D</label>
                <input id="optionD" name="optionD" type="text" class="form-control" required
                       value="<c:out value="${optTextByLabel['D']}"/>">
            </div>
        </div>

        <div class="form-grid">
            <div class="form-group">
                <label for="correctOption">Correct Option</label>
                <select id="correctOption" name="correctOption" class="form-control" required>
                    <option value="A" ${correctLabel == 'A' ? 'selected' : ''}>Option A</option>
                    <option value="B" ${correctLabel == 'B' ? 'selected' : ''}>Option B</option>
                    <option value="C" ${correctLabel == 'C' ? 'selected' : ''}>Option C</option>
                    <option value="D" ${correctLabel == 'D' ? 'selected' : ''}>Option D</option>
                </select>
            </div>
            <div class="form-group">
                <label for="questionOrder">Display Order (optional)</label>
                <input id="questionOrder" name="questionOrder" type="number" min="1" class="form-control"
                       value="<c:out value='${editQuestion != null ? editQuestion.questionOrder : questions.size() + 1}'/>">
            </div>
        </div>

        <div class="form-group">
            <label for="explanation">Answer Explanation (shown to students on review)</label>
            <input id="explanation" name="explanation" type="text" class="form-control"
                   placeholder="Why is this the correct answer?"
                   value="<c:out value='${editQuestion != null ? editQuestion.explanation : ""}'/>">
        </div>

        <button type="submit" class="btn btn-primary">
            <c:out value="${editQuestion != null ? 'Update Question' : 'Add Question'}"/>
        </button>
    </form>
</div>

<div class="card">
    <h2 class="card-title" style="margin-bottom:14px;">Question Bank (<c:out value="${questions.size()}"/>)</h2>
    <c:choose>
        <c:when test="${empty questions}">
            <div class="empty-state">No questions added yet. Use the form above to add your first question.</div>
        </c:when>
        <c:otherwise>
            <c:forEach var="q" items="${questions}" varStatus="st">
                <div style="border:1px solid var(--border); border-radius:10px; padding:16px; margin-bottom:14px;">
                    <div style="display:flex; justify-content:space-between; gap:12px; align-items:flex-start; flex-wrap:wrap;">
                        <div>
                            <span class="badge badge-primary">Q<c:out value="${st.index + 1}"/></span>
                            <strong style="margin-left:8px;"><c:out value="${q.questionText}"/></strong>
                        </div>
                        <div class="btn-group">
                            <a href="${pageContext.request.contextPath}/creator/questions?quizId=${quiz.id}&editId=${q.id}" class="btn btn-sm btn-outline">Edit</a>
                            <form method="post" action="${pageContext.request.contextPath}/creator/questions" style="margin:0;">
                                <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                                <input type="hidden" name="quizId" value="${quiz.id}">
                                <input type="hidden" name="questionId" value="${q.id}">
                                <input type="hidden" name="action" value="delete">
                                <button type="submit" class="btn btn-sm btn-danger"
                                        data-confirm="Delete question #${st.index + 1}?">Delete</button>
                            </form>
                        </div>
                    </div>

                    <div style="margin-top:10px; display:grid; grid-template-columns:repeat(auto-fit, minmax(220px, 1fr)); gap:8px;">
                        <c:forEach var="opt" items="${optionsMap[q.id]}">
                            <div style="padding:8px 10px; border-radius:8px; border:1px solid ${opt.correct ? '#6ee7b7' : 'var(--border)'}; background:${opt.correct ? 'var(--success-soft)' : 'var(--surface-muted)'}; font-size:0.88rem;">
                                <strong><c:out value="${opt.optionLabel}"/>.</strong> <c:out value="${opt.optionText}"/>
                                <c:if test="${opt.correct}">
                                    <span class="badge badge-success" style="margin-left:6px;">Correct</span>
                                </c:if>
                            </div>
                        </c:forEach>
                    </div>
                    <c:if test="${not empty q.explanation}">
                        <div style="margin-top:8px; font-size:0.82rem; color:var(--text-muted);">
                            <strong>Explanation:</strong> <c:out value="${q.explanation}"/>
                        </div>
                    </c:if>
                </div>
            </c:forEach>
        </c:otherwise>
    </c:choose>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
