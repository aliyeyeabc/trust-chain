package com.trustchain.audit;

import com.trustchain.auth.AuthUser;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class AuditService {

    private final JdbcTemplate jdbcTemplate;

    public AuditService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void record(AuthUser user, String action, String targetType, String targetId, String detail) {
        jdbcTemplate.update(
                "INSERT INTO tc_audit_log (user_id, username, action, target_type, target_id, detail) VALUES (?, ?, ?, ?, ?, ?)",
                user == null ? null : user.getId(),
                user == null ? null : user.getUsername(),
                action,
                targetType,
                targetId,
                detail
        );
    }

    public List<Map<String, Object>> latest(int limit) {
        return jdbcTemplate.queryForList(
                "SELECT id, user_id, username, action, target_type, target_id, detail, created_at FROM tc_audit_log ORDER BY id DESC LIMIT ?",
                limit
        );
    }
}
