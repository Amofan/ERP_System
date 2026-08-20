package com.example.erp.system.controller;

import com.example.erp.audit.AuditAction;
import com.example.erp.audit.AuditContext;
import com.example.erp.common.PageQuery;
import com.example.erp.common.PageResult;
import com.example.erp.common.Result;
import com.example.erp.common.validation.ActiveStatus;
import com.example.erp.system.dto.SysUserRequest;
import com.example.erp.system.service.SysUserService;
import com.example.erp.system.vo.SysUserVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Objects;

@Validated
@RestController
@RequestMapping("/api/system/users")
@RequiredArgsConstructor
public class SysUserController {
    private final SysUserService service;

    @GetMapping
    @PreAuthorize("hasAuthority('system:user:list')")
    public Result<PageResult<SysUserVO>> list(@Valid PageQuery query) {
        return Result.success(service.list(query));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('system:user:list')")
    public Result<SysUserVO> get(@PathVariable Long id) {
        return Result.success(service.get(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('system:user:create')")
    public Result<SysUserVO> create(@Valid @RequestBody SysUserRequest request) {
        SysUserVO created = service.create(request);
        AuditContext.setTargetId(created.id());
        return Result.success(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('system:user:update')")
    public Result<SysUserVO> update(@PathVariable Long id, @Valid @RequestBody SysUserRequest request) {
        SysUserVO existing = service.get(id);
        if (!Objects.equals(existing.roleId(), request.roleId())) {
            AuditContext.setAction(AuditAction.USER_ROLE_CHANGE);
        }
        return Result.success(service.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('system:user:delete')")
    public Result<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return Result.success();
    }

    @PostMapping("/{id}/enable")
    @PreAuthorize("hasAuthority('system:user:update')")
    public Result<SysUserVO> enable(@PathVariable Long id) {
        return Result.success(service.setStatus(id, ActiveStatus.ACTIVE.name()));
    }

    @PostMapping("/{id}/disable")
    @PreAuthorize("hasAuthority('system:user:update')")
    public Result<SysUserVO> disable(@PathVariable Long id) {
        return Result.success(service.setStatus(id, ActiveStatus.DISABLED.name()));
    }

    @PostMapping("/{id}/reset-password")
    @PreAuthorize("hasAuthority('system:user:reset-password')")
    public Result<Void> reset(@PathVariable Long id) {
        service.resetPassword(id);
        return Result.success();
    }
}
