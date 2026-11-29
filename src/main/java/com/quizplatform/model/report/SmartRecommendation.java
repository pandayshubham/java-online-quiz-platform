package com.quizplatform.model.report;

/**
 * Represents a data-driven study or quiz recommendation generated for a participant
 * based on their actual quiz attempt history, accuracy, and completion pacing.
 */
public class SmartRecommendation {

    private String category;    // REVIEW, NEXT_QUIZ, PACING, TREND
    private String badgeClass;  // badge-warning, badge-primary, badge-danger, badge-success
    private String title;
    private String message;
    private String actionLabel;
    private String actionPath;

    public SmartRecommendation() {
    }

    public SmartRecommendation(String category, String badgeClass, String title,
                               String message, String actionLabel, String actionPath) {
        this.category = category;
        this.badgeClass = badgeClass;
        this.title = title;
        this.message = message;
        this.actionLabel = actionLabel;
        this.actionPath = actionPath;
    }

    public String getCategory() {
        return category;
    }

    public String getBadgeClass() {
        return badgeClass;
    }

    public String getTitle() {
        return title;
    }

    public String getMessage() {
        return message;
    }

    public String getActionLabel() {
        return actionLabel;
    }

    public String getActionPath() {
        return actionPath;
    }
}
