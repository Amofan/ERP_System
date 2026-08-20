package com.example.erp.security;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import com.example.erp.common.Result;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.MediaType;
import java.io.IOException;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtTokenProvider tokenProvider;
    private final ErpUserDetailsService userDetailsService;
    private final ObjectMapper objectMapper;
    public JwtAuthenticationFilter(JwtTokenProvider tokenProvider, ErpUserDetailsService userDetailsService, ObjectMapper objectMapper) {
        this.tokenProvider = tokenProvider;
        this.userDetailsService = userDetailsService;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7);
            try {
                if (tokenProvider.isValid(token)) {
                    Claims claims = tokenProvider.parse(token);
                    ErpUserPrincipal principal = (ErpUserPrincipal) userDetailsService.loadUserByUsername(claims.getSubject());
                    String tokenVersion = claims.get("credentialVersion", String.class);
                    String currentVersion = tokenProvider.credentialVersion(principal.getPassword());
                    if (principal.isEnabled() && currentVersion.equals(tokenVersion)) {
                        SecurityContextHolder.getContext().setAuthentication(
                            new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities())
                        );
                        if (Boolean.TRUE.equals(claims.get("mustChangePassword", Boolean.class))
                            && !"/api/auth/change-password".equals(request.getRequestURI())) {
                            response.setStatus(403);
                            response.setCharacterEncoding("UTF-8");
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            response.getWriter().write(objectMapper.writeValueAsString(Result.error(403, "首次登录请先修改初始密码")));
                            return;
                        }
                    }
                }
            } catch (UsernameNotFoundException ignored) {
                SecurityContextHolder.clearContext();
            }
        }
        chain.doFilter(request, response);
    }
}
