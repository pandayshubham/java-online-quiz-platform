package com.quizplatform.service.impl;

import com.quizplatform.dao.AuditLogDAO;
import com.quizplatform.dao.impl.AuditLogDAOImpl;
import com.quizplatform.model.AuditLog;
import com.quizplatform.model.User;
import com.quizplatform.service.AuditService;
import java.util.List;

/**
 * Implementation of AuditService.
 * Uses non-blocking persistence for audit events so primary application flows remain resilient.
 */
public class AuditServiceImpl implements AuditService {

    private final AuditLogDAO auditLogDAO;

    public AuditServiceImpl() {
        this(new AuditLogDAOImpl());
    }

    public AuditServiceImpl(AuditLogDAO auditLogDAO) {
        this.auditLogDAO = auditLogDAO;
    }

    @Override
    public void recordEvent(User actor, String fallbackEmail, String fallbackRole,
                            String actionType, String targetEntity, String details,
                            String ipAddress, String severity) {
        try {
            Integer userId = actor != null ? actor.getId() : null;
            String email = actor != null ? actor.getEmail() : fallbackEmail;
            String role = (actor != null && actor.getRole() != null) ? actor.getRole().name() : fallbackRole;
            AuditLog entry = new AuditLog(userId, email, role, actionType, targetEntity, details, ipAddress, severity);
            auditLogDAO.createLog(entry);
        } catch (Exception ignored) {
            // Audit failure must never break primary user actions
        }
    }

    @Override
    public List<AuditLog> getRecentLogs(int limit) {
        return auditLogDAO.findRecent(limit);
    }

    @Override
    public List<AuditLog> searchLogs(String severity, String actionType, String searchQuery, int limit) {
        return auditLogDAO.findFiltered(severity, actionType, searchQuery, limit);
    }

    @Override
    public int getTotalCount() {
        return auditLogDAO.countTotal();
    }

    @Override
    public int getCountBySeverity(String severity) {
        return auditLogDAO.countBySeverity(severity);
    }

    @Override
    public int getCountByActionType(String actionType) {
        return auditLogDAO.countByActionType(actionType);
    }
}
