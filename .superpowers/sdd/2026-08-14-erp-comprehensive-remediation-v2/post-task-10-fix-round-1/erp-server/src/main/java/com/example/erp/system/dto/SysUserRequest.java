package com.example.erp.system.dto;

import com.example.erp.common.validation.ActiveStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record SysUserRequest(
    @NotBlank(message = "用户名不能为空") String username,
    @NotBlank(message = "姓名不能为空") String realName,
    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^(1[3-9]\\d{9}|0\\d{2,3}-?\\d{7,8})$", message = "手机号格式不正确") String phone,
    @NotNull(message = "部门不能为空") Long departmentId,
    @NotNull(message = "角色不能为空") Long roleId,
    ActiveStatus status
) {}
