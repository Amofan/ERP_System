package com.example.erp.auth.dto;

import java.util.List;

public record LoginResponse(String token, long expiresIn, boolean mustChangePassword, UserInfo user) {
    public record UserInfo(Long id, String username, String realName, List<String> roles, List<String> permissions) {}
}
