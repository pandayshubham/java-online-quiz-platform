package com.quizplatform.service.impl;

import com.quizplatform.dao.QuestionDAO;
import com.quizplatform.dao.QuizAttemptDAO;
import com.quizplatform.dao.QuizDAO;
import com.quizplatform.dao.SystemSettingDAO;
import com.quizplatform.dao.impl.QuestionDAOImpl;
import com.quizplatform.dao.impl.QuizAttemptDAOImpl;
import com.quizplatform.dao.impl.QuizDAOImpl;
import com.quizplatform.dao.impl.SystemSettingDAOImpl;
import com.quizplatform.model.AttemptStatus;
import com.quizplatform.model.Quiz;
import com.quizplatform.model.QuizAttempt;
import com.quizplatform.model.SystemSetting;
import com.quizplatform.model.report.SmartRecommendation;
import com.quizplatform.service.RecommendationService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Rule-based performance analytics engine that generates actionable study
 * recommendations from real participant quiz attempts and available quizzes.
 */
public class RecommendationServiceImpl implements RecommendationService {

    private final QuizDAO quizDAO;
    private final QuestionDAO questionDAO;
    private final QuizAttemptDAO attemptDAO;
    private final SystemSettingDAO settingDAO;

    public RecommendationServiceImpl() {
        this(new QuizDAOImpl(), new QuestionDAOImpl(), new QuizAttemptDAOImpl(), new SystemSettingDAOImpl());
    }

    public RecommendationServiceImpl(QuizDAO quizDAO, QuestionDAO questionDAO,
                                     QuizAttemptDAO attemptDAO, SystemSettingDAO settingDAO) {
        this.quizDAO = quizDAO;
        this.questionDAO = questionDAO;
        this.attemptDAO = attemptDAO;
        this.settingDAO = settingDAO;
    }

    @Override
    public List<SmartRecommendation> getParticipantRecommendations(int participantId) {
        List<SmartRecommendation> recommendations = new ArrayList<>();
        List<Quiz> approvedQuizzes = quizDAO.findApprovedQuizzes();
        List<QuizAttempt> allAttempts = attemptDAO.findByParticipantId(participantId);

        int maxAttempts = getMaxAttempts();

        Map<Integer, List<QuizAttempt>> attemptsByQuiz = new HashMap<>();
        List<QuizAttempt> finished = new ArrayList<>();
        int expiredCount = 0;

        for (QuizAttempt a : allAttempts) {
            attemptsByQuiz.computeIfAbsent(a.getQuizId(), k -> new ArrayList<>()).add(a);
            if (a.getStatus() != AttemptStatus.IN_PROGRESS) {
                finished.add(a);
            }
            if (a.getStatus() == AttemptStatus.TIME_EXPIRED) {
                expiredCount++;
            }
        }

        // 1. Recommend resuming any active IN_PROGRESS attempt first
        for (QuizAttempt a : allAttempts) {
            if (a.getStatus() == AttemptStatus.IN_PROGRESS) {
                Quiz q = findQuizInList(approvedQuizzes, a.getQuizId());
                if (q != null) {
                    recommendations.add(new SmartRecommendation(
                            "RESUME", "badge-warning",
                            "Resume Unfinished Quiz: " + q.getTitle(),
                            "You have an active attempt in progress. Complete it before the server timer expires.",
                            "Resume Now", "/quiz/take?attemptId=" + a.getId()
                    ));
                    break;
                }
            }
        }

        // 2. Recommend weak quizzes (< 75% best score) that still have attempts remaining
        for (Quiz q : approvedQuizzes) {
            if (questionDAO.getQuestionCountByQuizId(q.getId()) == 0) {
                continue;
            }
            List<QuizAttempt> qAttempts = attemptsByQuiz.getOrDefault(q.getId(), List.of());
            int finishedForQuiz = 0;
            double bestPct = -1.0;
            for (QuizAttempt a : qAttempts) {
                if (a.getStatus() != AttemptStatus.IN_PROGRESS) {
                    finishedForQuiz++;
                    if (a.getPercentage() > bestPct) {
                        bestPct = a.getPercentage();
                    }
                }
            }
            if (finishedForQuiz > 0 && bestPct < 75.0 && finishedForQuiz < maxAttempts) {
                recommendations.add(new SmartRecommendation(
                        "REVIEW", "badge-danger",
                        "Recommended Review: " + q.getTitle(),
                        "Your best score is " + bestPct + "%. Review answer explanations from your last attempt and retake (" + (maxAttempts - finishedForQuiz) + " attempt(s) left).",
                        "Retake Quiz", "/quiz/instructions?quizId=" + q.getId()
                ));
            }
        }

        // 3. Recommend untried approved quizzes
        for (Quiz q : approvedQuizzes) {
            int qCount = questionDAO.getQuestionCountByQuizId(q.getId());
            if (qCount > 0 && !attemptsByQuiz.containsKey(q.getId())) {
                recommendations.add(new SmartRecommendation(
                        "NEXT_QUIZ", "badge-primary",
                        "Explore Next Quiz: " + q.getTitle(),
                        qCount + " questions • " + q.getDurationMinutes() + " min. You haven't attempted this assessment yet.",
                        "Start Quiz", "/quiz/instructions?quizId=" + q.getId()
                ));
                if (recommendations.size() >= 4) {
                    break;
                }
            }
        }

        // 4. Pacing / Time-Management Insight
        if (finished.size() >= 2 && (expiredCount * 100.0 / finished.size()) >= 30.0) {
            recommendations.add(new SmartRecommendation(
                    "PACING", "badge-warning",
                    "Time Management Tip",
                    expiredCount + " of your " + finished.size() + " completed attempts hit the time limit. Use the question palette to skip tough questions and return later.",
                    "View History", "/participant/history"
            ));
        }

        // 5. Recent Accuracy Trend Insight
        if (finished.size() >= 2) {
            double latest = finished.get(0).getPercentage();
            double previous = finished.get(1).getPercentage();
            if (latest > previous + 5.0) {
                recommendations.add(new SmartRecommendation(
                        "TREND", "badge-success",
                        "Upward Momentum (+" + Math.round((latest - previous) * 10.0) / 10.0 + "%)",
                        "Your accuracy improved from " + previous + "% to " + latest + "% in your latest quiz. Keep up the steady progress!",
                        "View Leaderboard", "/leaderboard"
                ));
            }
        }

        return recommendations;
    }

    private Quiz findQuizInList(List<Quiz> list, int quizId) {
        for (Quiz q : list) {
            if (q.getId() == quizId) return q;
        }
        return null;
    }

    private int getMaxAttempts() {
        if (settingDAO == null) return 3;
        SystemSetting s = settingDAO.findByKey("maximum_attempts");
        if (s == null || s.getSettingValue() == null) return 3;
        try {
            int v = Integer.parseInt(s.getSettingValue().trim());
            return v > 0 ? v : 3;
        } catch (NumberFormatException e) {
            return 3;
        }
    }
}
