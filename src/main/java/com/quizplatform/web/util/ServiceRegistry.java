package com.quizplatform.web.util;

import com.quizplatform.service.AuditService;
import com.quizplatform.service.AuthenticationService;
import com.quizplatform.service.LeaderboardService;
import com.quizplatform.service.MessageService;
import com.quizplatform.service.NotificationService;
import com.quizplatform.service.PerformanceReportService;
import com.quizplatform.service.QuestionService;
import com.quizplatform.service.QuizAttemptService;
import com.quizplatform.service.QuizReminderService;
import com.quizplatform.service.QuizService;
import com.quizplatform.service.RecommendationService;
import com.quizplatform.service.SystemSettingsService;
import com.quizplatform.service.UserService;
import com.quizplatform.service.impl.AuditServiceImpl;
import com.quizplatform.service.impl.AuthenticationServiceImpl;
import com.quizplatform.service.impl.LeaderboardServiceImpl;
import com.quizplatform.service.impl.MessageServiceImpl;
import com.quizplatform.service.impl.NotificationServiceImpl;
import com.quizplatform.service.impl.PerformanceReportServiceImpl;
import com.quizplatform.service.impl.QuestionServiceImpl;
import com.quizplatform.service.impl.QuizAttemptServiceImpl;
import com.quizplatform.service.impl.QuizReminderServiceImpl;
import com.quizplatform.service.impl.QuizServiceImpl;
import com.quizplatform.service.impl.RecommendationServiceImpl;
import com.quizplatform.service.impl.SystemSettingsServiceImpl;
import com.quizplatform.service.impl.UserServiceImpl;

/**
 * Central registry of shared stateless service instances reused by web Servlets.
 * Ensures the web layer delegates business logic and database operations directly
 * to the existing service and DAO layers without duplication.
 */
public final class ServiceRegistry {

    private static final AuthenticationService AUTH_SERVICE = new AuthenticationServiceImpl();
    private static final UserService USER_SERVICE = new UserServiceImpl();
    private static final QuizService QUIZ_SERVICE = new QuizServiceImpl();
    private static final QuestionService QUESTION_SERVICE = new QuestionServiceImpl();
    private static final QuizAttemptService ATTEMPT_SERVICE = new QuizAttemptServiceImpl();
    private static final PerformanceReportService REPORT_SERVICE = new PerformanceReportServiceImpl();
    private static final LeaderboardService LEADERBOARD_SERVICE = new LeaderboardServiceImpl();
    private static final SystemSettingsService SETTINGS_SERVICE = new SystemSettingsServiceImpl();
    private static final MessageService MESSAGE_SERVICE = new MessageServiceImpl();
    private static final NotificationService NOTIFICATION_SERVICE = new NotificationServiceImpl();
    private static final QuizReminderService REMINDER_SERVICE = new QuizReminderServiceImpl();
    private static final AuditService AUDIT_SERVICE = new AuditServiceImpl();
    private static final RecommendationService RECOMMENDATION_SERVICE = new RecommendationServiceImpl();

    private ServiceRegistry() {
    }

    public static AuthenticationService authService() {
        return AUTH_SERVICE;
    }

    public static UserService userService() {
        return USER_SERVICE;
    }

    public static QuizService quizService() {
        return QUIZ_SERVICE;
    }

    public static QuestionService questionService() {
        return QUESTION_SERVICE;
    }

    public static QuizAttemptService attemptService() {
        return ATTEMPT_SERVICE;
    }

    public static PerformanceReportService reportService() {
        return REPORT_SERVICE;
    }

    public static LeaderboardService leaderboardService() {
        return LEADERBOARD_SERVICE;
    }

    public static SystemSettingsService settingsService() {
        return SETTINGS_SERVICE;
    }

    public static MessageService messageService() {
        return MESSAGE_SERVICE;
    }

    public static NotificationService notificationService() {
        return NOTIFICATION_SERVICE;
    }

    public static QuizReminderService reminderService() {
        return REMINDER_SERVICE;
    }

    public static AuditService auditService() {
        return AUDIT_SERVICE;
    }

    public static RecommendationService recommendationService() {
        return RECOMMENDATION_SERVICE;
    }
}
