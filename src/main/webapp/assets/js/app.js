document.addEventListener("DOMContentLoaded", () => {
    const navToggle = document.getElementById("navToggle");
    const navWrap = document.getElementById("topbarNavWrap");
    if (navToggle && navWrap) {
        navToggle.addEventListener("click", () => {
            navWrap.classList.toggle("open");
        });
    }

    document.querySelectorAll("[data-confirm]").forEach((el) => {
        el.addEventListener("click", (e) => {
            const msg = el.getAttribute("data-confirm");
            if (msg && !window.confirm(msg)) {
                e.preventDefault();
            }
        });
    });

    initExamRunner();
});

function initExamRunner() {
    const form = document.getElementById("quizTakeForm");
    if (!form) {
        return;
    }

    const cards = Array.from(document.querySelectorAll(".question-slide"));
    const paletteBtns = Array.from(document.querySelectorAll(".palette-btn"));
    const prevBtn = document.getElementById("prevQuestionBtn");
    const nextBtn = document.getElementById("nextQuestionBtn");
    const submitBtn = document.getElementById("submitQuizBtn");
    const progressLabel = document.getElementById("examProgressLabel");
    const progressBar = document.getElementById("examProgressBar");
    const answeredCountEl = document.getElementById("answeredCountLabel");
    const timerEl = document.getElementById("examTimer");
    const timeExpiredInput = document.getElementById("timeExpiredInput");

    const attemptId = form.getAttribute("data-attempt-id");
    const saveUrl = form.getAttribute("data-save-url");
    const integrityUrl = form.getAttribute("data-integrity-url");
    const csrfToken = form.getAttribute("data-csrf");
    const integrityBanner = document.getElementById("integrityWarningBanner");
    const integrityCountEl = document.getElementById("integrityWarningCount");

    let currentIdx = 0;
    let remainingSeconds = parseInt(form.getAttribute("data-remaining-seconds") || "0", 10);
    let isSubmitting = false;

    document.addEventListener("visibilitychange", () => {
        if (document.hidden && !isSubmitting && integrityUrl && attemptId) {
            const body = new URLSearchParams({
                attemptId,
                eventType: "TAB_SWITCH",
                _csrf: csrfToken || ""
            });
            fetch(integrityUrl, {
                method: "POST",
                headers: {
                    "Content-Type": "application/x-www-form-urlencoded",
                    "X-CSRF-Token": csrfToken || ""
                },
                body: body.toString()
            })
                .then((r) => r.json())
                .then((data) => {
                    if (data && data.logged && integrityBanner && integrityCountEl) {
                        integrityCountEl.textContent = String(data.warningCount);
                        integrityBanner.style.display = "block";
                    }
                })
                .catch(() => {});
        }
    });

    function updateProgressUI() {
        const total = cards.length;
        let answered = 0;

        cards.forEach((card, idx) => {
            const qId = card.getAttribute("data-question-id");
            const checked = form.querySelector(`input[name="q_${qId}"]:checked`);
            const pBtn = paletteBtns[idx];
            if (checked) {
                answered++;
                if (pBtn) pBtn.classList.add("answered");
            } else if (pBtn) {
                pBtn.classList.remove("answered");
            }
            card.querySelectorAll(".option-choice").forEach((lbl) => {
                const radio = lbl.querySelector("input[type='radio']");
                lbl.classList.toggle("selected", Boolean(radio && radio.checked));
            });
        });

        if (answeredCountEl) {
            answeredCountEl.textContent = `${answered} / ${total} answered`;
        }
        if (progressBar && total > 0) {
            progressBar.style.width = `${Math.round((answered * 100) / total)}%`;
        }
    }

    function showQuestion(index) {
        if (index < 0 || index >= cards.length) return;
        currentIdx = index;
        cards.forEach((c, idx) => {
            c.style.display = idx === currentIdx ? "block" : "none";
        });
        paletteBtns.forEach((btn, idx) => {
            btn.classList.toggle("current", idx === currentIdx);
        });
        if (progressLabel) {
            progressLabel.textContent = `Question ${currentIdx + 1} of ${cards.length}`;
        }
        if (prevBtn) prevBtn.disabled = currentIdx === 0;
        if (nextBtn) nextBtn.disabled = currentIdx === cards.length - 1;
    }

    paletteBtns.forEach((btn, idx) => {
        btn.addEventListener("click", () => showQuestion(idx));
    });

    if (prevBtn) {
        prevBtn.addEventListener("click", () => showQuestion(currentIdx - 1));
    }
    if (nextBtn) {
        nextBtn.addEventListener("click", () => showQuestion(currentIdx + 1));
    }

    form.querySelectorAll("input[type='radio']").forEach((radio) => {
        radio.addEventListener("change", () => {
            updateProgressUI();
            const qId = radio.getAttribute("data-question-id");
            const optId = radio.value;
            if (saveUrl && attemptId && qId && optId) {
                const body = new URLSearchParams({
                    attemptId,
                    questionId: qId,
                    optionId: optId,
                    _csrf: csrfToken || ""
                });
                fetch(saveUrl, {
                    method: "POST",
                    headers: {
                        "Content-Type": "application/x-www-form-urlencoded",
                        "X-CSRF-Token": csrfToken || ""
                    },
                    body: body.toString()
                }).catch(() => {});
            }
        });
    });

    function submitExam(expired) {
        if (isSubmitting) return;
        isSubmitting = true;
        if (timeExpiredInput) {
            timeExpiredInput.value = expired ? "true" : "false";
        }
        if (submitBtn) {
            submitBtn.disabled = true;
            submitBtn.textContent = expired ? "Time Expired — Submitting..." : "Submitting...";
        }
        form.submit();
    }

    if (submitBtn) {
        submitBtn.addEventListener("click", (e) => {
            e.preventDefault();
            if (window.confirm("Submit your quiz answers now? You cannot change them afterward.")) {
                submitExam(false);
            }
        });
    }

    function formatTime(sec) {
        const clamped = Math.max(0, sec);
        const mins = Math.floor(clamped / 60);
        const secs = clamped % 60;
        return `${String(mins).padStart(2, "0")}:${String(secs).padStart(2, "0")}`;
    }

    function renderTimer() {
        if (!timerEl) return;
        timerEl.textContent = formatTime(remainingSeconds);
        timerEl.classList.remove("warning", "danger");
        if (remainingSeconds <= 30) {
            timerEl.classList.add("danger");
        } else if (remainingSeconds <= 120) {
            timerEl.classList.add("warning");
        }
    }

    showQuestion(0);
    updateProgressUI();
    renderTimer();

    const interval = window.setInterval(() => {
        remainingSeconds--;
        renderTimer();
        if (remainingSeconds <= 0) {
            window.clearInterval(interval);
            submitExam(true);
        }
    }, 1000);
}
