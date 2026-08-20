package com.example.erp.audit;

import com.example.erp.security.ErpUserPrincipal;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class AuditLogFilter extends OncePerRequestFilter {
    private final AuditTargetResolver targetResolver;
    private final AuditLogWriter writer;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        AuditContext.clear();
        Optional<AuditTargetResolver.ResolvedAudit> resolved = Optional.empty();
        Throwable originalFailure = null;
        try {
            resolved = targetResolver.resolve(request);
            chain.doFilter(request, response);
        } catch (ServletException | IOException | RuntimeException exception) {
            originalFailure = exception;
            throw exception;
        } catch (Error error) {
            originalFailure = error;
            throw error;
        } finally {
            try {
                if (resolved.isPresent()) {
                    persist(request, response, resolved.get(), originalFailure);
                }
            } finally {
                AuditContext.clear();
            }
        }
    }

    private void persist(HttpServletRequest request, HttpServletResponse response,
                         AuditTargetResolver.ResolvedAudit resolved, Throwable originalFailure) {
        AuditContext.Failure contextFailure = AuditContext.getFailure();
        String exceptionCategory = contextFailure.exceptionCategory();
        if (exceptionCategory == null && originalFailure != null) {
            exceptionCategory = "request_failure";
        }
        Long contextTargetId = AuditContext.getTargetId();
        Long targetId = contextTargetId == null ? resolved.targetId() : contextTargetId;
        AuditAction contextAction = AuditContext.getAction();
        AuditAction action = contextAction == null ? resolved.action() : contextAction;
        int status = response.getStatus();
        if (originalFailure != null && status < 400) status = 500;
        try {
            writer.write(currentUserId(), action, targetId, request.getMethod(),
                request.getRequestURI(), clientIp(request), status, exceptionCategory,
                contextFailure.businessCode());
        } catch (RuntimeException auditFailure) {
            log.warn("Audit persistence failed for action={} status={} error={}",
                action.code(), status, auditFailure.getClass().getSimpleName());
        }
    }

    private Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof ErpUserPrincipal principal) {
            return principal.id();
        }
        return null;
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        return forwarded == null || forwarded.isBlank()
            ? request.getRemoteAddr()
            : forwarded.split(",", 2)[0].trim();
    }
}
