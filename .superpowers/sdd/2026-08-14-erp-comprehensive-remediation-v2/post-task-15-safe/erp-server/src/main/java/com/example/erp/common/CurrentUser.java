package com.example.erp.common;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import com.example.erp.security.ErpUserPrincipal;

public final class CurrentUser {
    private CurrentUser() {}
    public static String username() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication == null ? "anonymous" : authentication.getName();
    }

    public static Long id() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof ErpUserPrincipal principal) return principal.id();
        throw new IllegalStateException("当前请求没有已认证用户");
    }
}
