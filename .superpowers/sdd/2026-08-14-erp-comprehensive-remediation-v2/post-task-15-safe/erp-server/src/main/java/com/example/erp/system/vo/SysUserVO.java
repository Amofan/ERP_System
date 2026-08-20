package com.example.erp.system.vo;

import java.time.LocalDateTime;
import java.util.List;

public record SysUserVO(
    Long id,
    String username,
    String realName,
    String phone,
    Long departmentId,
    String departmentName,
    Long roleId,
    String roleCode,
    String roleName,
    String status,
    LocalDateTime lastLoginAt,
    List<String> roles,
    List<String> permissions,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {
    public SysUserVO {
        roles = roles == null ? List.of() : List.copyOf(roles);
        permissions = permissions == null ? List.of() : List.copyOf(permissions);
    }
}
