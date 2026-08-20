package com.example.erp.system.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.example.erp.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_user")
public class SysUser extends BaseEntity {
    private String username;
    private String realName;
    private String phone;
    @JsonIgnore private String passwordHash;
    private Long deptId;
    private String status;
    private LocalDateTime lastLoginAt;
    @TableField(exist = false) private String department;
    @TableField(exist = false) private String role;
    @TableField(exist = false) private List<String> roles;
    @TableField(exist = false) private List<String> permissions;
}
