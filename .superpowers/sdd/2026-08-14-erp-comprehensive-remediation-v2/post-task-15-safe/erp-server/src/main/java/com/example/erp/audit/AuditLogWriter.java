package com.example.erp.audit;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class AuditLogWriter {
    private final JdbcTemplate jdbcTemplate;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void write(Long userId, AuditAction action, Long targetId, String requestMethod,
                      String requestUri, String ip, int status, String exceptionCategory,
                      Integer businessCode) {
        String detail = detail(status, exceptionCategory, businessCode);
        jdbcTemplate.update("""
            INSERT INTO sys_audit_log(
                user_id, module, action, target_id, request_method, request_uri, ip, detail, created_at
            ) VALUES(?, ?, ?, ?, ?, ?, ?, ?, ?)
            """, userId, action.module(), action.code(), targetId, requestMethod, requestUri,
            ip, detail, LocalDateTime.now());
    }

    private String detail(int status, String exceptionCategory, Integer businessCode) {
        StringBuilder detail = new StringBuilder("status=").append(status)
            .append(";exception=").append(exceptionCategory == null ? "none" : exceptionCategory);
        if (businessCode != null) detail.append(";business_code=").append(businessCode);
        return detail.toString();
    }
}
