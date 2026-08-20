package com.example.erp.audit;

import jakarta.servlet.ServletException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuditLogFilterTest {
    @AfterEach
    void clearContext() {
        AuditContext.clear();
        SecurityContextHolder.clearContext();
    }

    @Test
    void escapingFailureIsRethrownAndAuditedAs500EvenWhenWriterAlsoFails() {
        AuditTargetResolver resolver = mock(AuditTargetResolver.class);
        AuditLogWriter writer = mock(AuditLogWriter.class);
        AuditLogFilter filter = new AuditLogFilter(resolver, writer);
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/customers");
        MockHttpServletResponse response = new MockHttpServletResponse();
        ServletException original = new ServletException("downstream failed");
        when(resolver.resolve(request)).thenReturn(Optional.of(
            new AuditTargetResolver.ResolvedAudit(AuditAction.CUSTOMER_CREATE, null)));
        doThrow(new IllegalStateException("audit unavailable")).when(writer).write(
            any(), any(), any(), anyString(), anyString(), anyString(), anyInt(), any(), any());

        assertThatThrownBy(() -> filter.doFilter(request, response, (ignoredRequest, ignoredResponse) -> {
            throw original;
        })).isSameAs(original);

        verify(writer).write(isNull(), eq(AuditAction.CUSTOMER_CREATE), isNull(), eq("POST"),
            eq("/api/customers"), anyString(), eq(500), eq("request_failure"), isNull());
        assertContextCleared();
    }

    @Test
    void writerFailureDoesNotReplaceSuccessfulBusinessResponse() throws Exception {
        AuditTargetResolver resolver = mock(AuditTargetResolver.class);
        AuditLogWriter writer = mock(AuditLogWriter.class);
        AuditLogFilter filter = new AuditLogFilter(resolver, writer);
        MockHttpServletRequest request = new MockHttpServletRequest("PUT", "/api/system/users/7");
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(resolver.resolve(request)).thenReturn(Optional.of(
            new AuditTargetResolver.ResolvedAudit(AuditAction.USER_UPDATE, 7L)));
        doThrow(new IllegalStateException("audit unavailable")).when(writer).write(
            any(), any(), any(), anyString(), anyString(), anyString(), anyInt(), any(), any());

        filter.doFilter(request, response, (ignoredRequest, ignoredResponse) -> {
            AuditContext.setAction(AuditAction.USER_ROLE_CHANGE);
            response.setStatus(202);
        });

        assertThat(response.getStatus()).isEqualTo(202);
        verify(writer).write(isNull(), eq(AuditAction.USER_ROLE_CHANGE), eq(7L), eq("PUT"),
            eq("/api/system/users/7"), anyString(), eq(202), isNull(), isNull());
        assertContextCleared();
    }

    @Test
    void targetAndActionOverridesDoNotLeakToTheNextInvocation() throws Exception {
        AuditTargetResolver resolver = mock(AuditTargetResolver.class);
        AuditLogWriter writer = mock(AuditLogWriter.class);
        AuditLogFilter filter = new AuditLogFilter(resolver, writer);
        MockHttpServletRequest first = new MockHttpServletRequest("PUT", "/api/system/users/7");
        MockHttpServletRequest second = new MockHttpServletRequest("POST", "/api/customers");
        when(resolver.resolve(first)).thenReturn(Optional.of(
            new AuditTargetResolver.ResolvedAudit(AuditAction.USER_UPDATE, 7L)));
        when(resolver.resolve(second)).thenReturn(Optional.of(
            new AuditTargetResolver.ResolvedAudit(AuditAction.CUSTOMER_CREATE, null)));

        filter.doFilter(first, new MockHttpServletResponse(), (ignoredRequest, ignoredResponse) -> {
            AuditContext.setTargetId(99L);
            AuditContext.setAction(AuditAction.USER_ROLE_CHANGE);
            AuditContext.setFailure("business", 409);
        });
        filter.doFilter(second, new MockHttpServletResponse(), (ignoredRequest, ignoredResponse) -> {});

        verify(writer).write(isNull(), eq(AuditAction.USER_ROLE_CHANGE), eq(99L), eq("PUT"),
            eq("/api/system/users/7"), anyString(), eq(200), eq("business"), eq(409));
        verify(writer).write(isNull(), eq(AuditAction.CUSTOMER_CREATE), isNull(), eq("POST"),
            eq("/api/customers"), anyString(), eq(200), isNull(), isNull());
        assertContextCleared();
    }

    private void assertContextCleared() {
        assertThat(AuditContext.getTargetId()).isNull();
        assertThat(AuditContext.getAction()).isNull();
        assertThat(AuditContext.getFailure().exceptionCategory()).isNull();
        assertThat(AuditContext.getFailure().businessCode()).isNull();
    }
}
