package com.quizplatform.dao;

import com.quizplatform.model.AuditLog;
import java.util.List;

/**
 * DAO interface for security audit trail and exam integrity monitoring logs.
 */
public interface AuditLogDAO {

    int createLog(AuditLog log);

    List<AuditLog> findRecent(int limit);

    List<AuditLog> findFiltered(String severity, String actionType, String searchQuery, int limit);

    int countTotal();

    int countBySeverity(String severity);

    int countByActionType(String actionType);
}
