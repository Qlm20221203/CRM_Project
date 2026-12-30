package com.glowkid.crm.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * 关键操作审计。
 */
@Service
public class AuditService {
    private final JdbcTemplate jdbcTemplate;

    public AuditService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void log(Long userId, String module, String action, String targetId, String detail) {
        jdbcTemplate.update(
                "INSERT INTO sys_audit_log(id, user_id, module, action, target_id, detail) VALUES (?,?,?,?,?,JSON_OBJECT('msg', ?))",
                IdGenerator.nextId(), userId, module, action, targetId, detail);
    }
}
