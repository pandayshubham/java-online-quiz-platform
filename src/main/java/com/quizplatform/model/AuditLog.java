package com.quizplatform.model;

import java.time.LocalDateTime;

/**
 * Model representing a security, workflow, or exam-integrity audit log entry.
 */
public class AuditLog {

    private int id;
    private Integer userId;
    private String userEmail;
    private String userRole;
    private String actionType;
    private String targetEntity;
    private String details;
    private String ipAddress;
    private String severity; // INFO, WARNING, ALERT
    private LocalDateTime createdAt;

    public AuditLog() {
        this.severity = "INFO";
    }

    public AuditLog(Integer userId, String userEmail, String userRole, String actionType,
                    String targetEntity, String details, String ipAddress, String severity) {
        this.userId = userId;
        this.userEmail = userEmail;
        this.userRole = userRole;
        this.actionType = actionType;
        this.targetEntity = targetEntity;
        this.details = details;
        this.ipAddress = ipAddress;
        this.severity = severity != null ? severity : "INFO";
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public String getUserEmail() {
        return userEmail;
    }

    public void setUserEmail(String userEmail) {
        this.userEmail = userEmail;
    }

    public String getUserRole() {
        return userRole;
    }

    public void setUserRole(String userRole) {
        this.userRole = userRole;
    }

    public String getActionType() {
        return actionType;
    }

    public void setActionType(String actionType) {
        this.actionType = actionType;
    }

    public String getTargetEntity() {
        return targetEntity;
    }

    public void setTargetEntity(String targetEntity) {
        this.targetEntity = targetEntity;
    }

    public String getDetails() {
        return details;
    }

    public void setDetails(String details) {
        this.details = details;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }

    public String getSeverity() {
        return severity;
    }

    public void setSeverity(String severity) {
        this.severity = severity;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
