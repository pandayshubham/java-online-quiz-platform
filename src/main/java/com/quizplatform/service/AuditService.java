package com.quizplatform.service;

import com.quizplatform.model.AuditLog;
import com.quizplatform.model.User;
import java.util.List;

/**
 * Service for recording and querying security audit & exam integrity telemetry.
 */
public interface AuditService {

    void recordEvent(User actor, String fallbackEmail, String fallbackRole,
                     String actionType, String targetEntity, String details,
                     String ipAddress, String severity);

    List<AuditLog> getRecentLogs(int limit);

    List<AuditLog> searchLogs(String severity, String actionType, String searchQuery, int limit);

    int getTotalCount();

    int getCountBySeverity(String severity);

    int getCountByActionType(String actionType);
}
