package com.example.erp.system.vo;

import com.example.erp.system.entity.SysUser;
import java.util.List;

public final class SysUserVOAssembler {
    private SysUserVOAssembler() {}

    public static SysUserVO from(
        SysUser user,
        Long roleId,
        String roleCode,
        String roleName,
        List<String> roles,
        List<String> permissions
    ) {
        return new SysUserVO(
            user.getId(), user.getUsername(), user.getRealName(), user.getPhone(), user.getDeptId(),
            user.getDepartment(), roleId, roleCode, roleName, user.getStatus(), user.getLastLoginAt(),
            roles, permissions, user.getCreatedAt(), user.getUpdatedAt()
        );
    }
}
