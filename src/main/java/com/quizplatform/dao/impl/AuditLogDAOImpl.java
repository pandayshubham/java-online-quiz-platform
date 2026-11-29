package com.quizplatform.dao.impl;

import com.quizplatform.config.DatabaseConnection;
import com.quizplatform.dao.AuditLogDAO;
import com.quizplatform.exception.DatabaseException;
import com.quizplatform.model.AuditLog;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC implementation of AuditLogDAO.
 * Safely ensures the additive audit_logs table exists without altering existing data.
 */
public class AuditLogDAOImpl implements AuditLogDAO {

    private static volatile boolean tableEnsured = false;

    private void ensureTableExists() {
        if (tableEnsured) {
            return;
        }
        synchronized (AuditLogDAOImpl.class) {
            if (tableEnsured) {
                return;
            }
            String ddl = "CREATE TABLE IF NOT EXISTS audit_logs (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "user_id INT NULL, " +
                    "user_email VARCHAR(150), " +
                    "user_role VARCHAR(30), " +
                    "action_type VARCHAR(60) NOT NULL, " +
                    "target_entity VARCHAR(100), " +
                    "details VARCHAR(500), " +
                    "ip_address VARCHAR(64), " +
                    "severity ENUM('INFO', 'WARNING', 'ALERT') NOT NULL DEFAULT 'INFO', " +
                    "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                    "CONSTRAINT fk_audit_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL ON UPDATE CASCADE, " +
                    "INDEX idx_audit_user (user_id), " +
                    "INDEX idx_audit_action (action_type), " +
                    "INDEX idx_audit_severity (severity), " +
                    "INDEX idx_audit_created (created_at)" +
                    ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci";
            try (Connection conn = DatabaseConnection.getConnection();
                 Statement stmt = conn.createStatement()) {
                stmt.execute(ddl);
                tableEnsured = true;
            } catch (SQLException e) {
                throw new DatabaseException("Failed to verify audit_logs table", e);
            }
        }
    }

    @Override
    public int createLog(AuditLog log) {
        ensureTableExists();
        String sql = "INSERT INTO audit_logs (user_id, user_email, user_role, action_type, target_entity, details, ip_address, severity) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            if (log.getUserId() != null) {
                ps.setInt(1, log.getUserId());
            } else {
                ps.setNull(1, Types.INTEGER);
            }
            ps.setString(2, truncate(log.getUserEmail(), 150));
            ps.setString(3, truncate(log.getUserRole(), 30));
            ps.setString(4, truncate(log.getActionType(), 60));
            ps.setString(5, truncate(log.getTargetEntity(), 100));
            ps.setString(6, truncate(log.getDetails(), 500));
            ps.setString(7, truncate(log.getIpAddress(), 64));
            ps.setString(8, log.getSeverity() != null ? log.getSeverity() : "INFO");

            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    log.setId(id);
                    return id;
                }
            }
            return 0;
        } catch (SQLException e) {
            throw new DatabaseException("Error inserting audit log entry", e);
        }
    }

    @Override
    public List<AuditLog> findRecent(int limit) {
        return findFiltered(null, null, null, limit);
    }

    @Override
    public List<AuditLog> findFiltered(String severity, String actionType, String searchQuery, int limit) {
        ensureTableExists();
        StringBuilder sql = new StringBuilder("SELECT * FROM audit_logs WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (severity != null && !severity.isBlank() && !"ALL".equalsIgnoreCase(severity)) {
            sql.append(" AND severity = ?");
            params.add(severity.trim().toUpperCase());
        }
        if (actionType != null && !actionType.isBlank() && !"ALL".equalsIgnoreCase(actionType)) {
            sql.append(" AND action_type = ?");
            params.add(actionType.trim().toUpperCase());
        }
        if (searchQuery != null && !searchQuery.isBlank()) {
            sql.append(" AND (LOWER(COALESCE(user_email,'')) LIKE ? OR LOWER(COALESCE(target_entity,'')) LIKE ? OR LOWER(COALESCE(details,'')) LIKE ?)");
            String pat = "%" + searchQuery.trim().toLowerCase() + "%";
            params.add(pat);
            params.add(pat);
            params.add(pat);
        }
        sql.append(" ORDER BY id DESC LIMIT ?");
        params.add(Math.max(1, limit));

        List<AuditLog> logs = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                Object p = params.get(i);
                if (p instanceof String s) {
                    ps.setString(i + 1, s);
                } else if (p instanceof Integer n) {
                    ps.setInt(i + 1, n);
                }
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    logs.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Error querying audit logs", e);
        }
        return logs;
    }

    @Override
    public int countTotal() {
        return runCountQuery("SELECT COUNT(*) FROM audit_logs", null);
    }

    @Override
    public int countBySeverity(String severity) {
        return runCountQuery("SELECT COUNT(*) FROM audit_logs WHERE severity = ?", severity);
    }

    @Override
    public int countByActionType(String actionType) {
        return runCountQuery("SELECT COUNT(*) FROM audit_logs WHERE action_type = ?", actionType);
    }

    private int runCountQuery(String sql, String param) {
        ensureTableExists();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (param != null) {
                ps.setString(1, param);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Error counting audit logs", e);
        }
    }

    private AuditLog mapRow(ResultSet rs) throws SQLException {
        AuditLog log = new AuditLog();
        log.setId(rs.getInt("id"));
        int uid = rs.getInt("user_id");
        log.setUserId(rs.wasNull() ? null : uid);
        log.setUserEmail(rs.getString("user_email"));
        log.setUserRole(rs.getString("user_role"));
        log.setActionType(rs.getString("action_type"));
        log.setTargetEntity(rs.getString("target_entity"));
        log.setDetails(rs.getString("details"));
        log.setIpAddress(rs.getString("ip_address"));
        log.setSeverity(rs.getString("severity"));
        Timestamp ts = rs.getTimestamp("created_at");
        log.setCreatedAt(ts != null ? ts.toLocalDateTime() : null);
        return log;
    }

    private String truncate(String val, int maxLen) {
        if (val == null) return null;
        return val.length() <= maxLen ? val : val.substring(0, maxLen);
    }
}
