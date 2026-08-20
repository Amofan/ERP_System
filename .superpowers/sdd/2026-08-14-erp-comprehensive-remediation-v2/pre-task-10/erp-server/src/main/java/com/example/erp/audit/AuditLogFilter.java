package com.example.erp.audit;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Set;

@Slf4j
@Component
@RequiredArgsConstructor
public class AuditLogFilter extends OncePerRequestFilter {
    private static final Set<String> READ_METHODS = Set.of("GET", "HEAD", "OPTIONS");
    private final JdbcTemplate jdbcTemplate;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {
        chain.doFilter(request, response);
        if (!request.getRequestURI().startsWith("/api/") || READ_METHODS.contains(request.getMethod())) return;
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            String username = auth == null ? null : auth.getName();
            Long userId = username == null ? null : jdbcTemplate.query("SELECT id FROM sys_user WHERE username=?", rs -> rs.next() ? rs.getLong(1) : null, username);
            String module = request.getRequestURI().split("/").length > 2 ? request.getRequestURI().split("/")[2] : "unknown";
            jdbcTemplate.update("INSERT INTO sys_audit_log(user_id,module,action,target_id,request_method,request_uri,ip,detail,created_at) VALUES(?,?,?,?,?,?,?,?,?)",
                userId, module, request.getMethod() + " " + request.getRequestURI(), null, request.getMethod(), request.getRequestURI(), clientIp(request), "HTTP " + response.getStatus(), LocalDateTime.now());
        } catch (Exception exception) {
            log.warn("Failed to persist audit log for {} {}", request.getMethod(), request.getRequestURI(), exception);
        }
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        return forwarded == null || forwarded.isBlank() ? request.getRemoteAddr() : forwarded.split(",")[0].trim();
    }
}
