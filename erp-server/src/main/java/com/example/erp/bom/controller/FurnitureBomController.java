package com.example.erp.bom.controller;

import com.example.erp.audit.AuditContext;
import com.example.erp.bom.dto.FurnitureBomRequest;
import com.example.erp.bom.service.FurnitureBomService;
import com.example.erp.bom.vo.FurnitureBomVO;
import com.example.erp.common.PageQuery;
import com.example.erp.common.PageResult;
import com.example.erp.common.Result;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/boms")
@RequiredArgsConstructor
public class FurnitureBomController {
    private final FurnitureBomService service;

    @GetMapping
    @PreAuthorize("hasAuthority('bom:list')")
    public Result<PageResult<FurnitureBomVO>> list(@Valid PageQuery query) { return Result.success(service.list(query)); }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('bom:list')")
    public Result<FurnitureBomVO> get(@PathVariable Long id) { return Result.success(service.get(id)); }

    @PostMapping
    @PreAuthorize("hasAuthority('bom:create')")
    public Result<FurnitureBomVO> create(@Valid @RequestBody FurnitureBomRequest request) {
        FurnitureBomVO bom = service.create(request);
        AuditContext.setTargetId(bom.id());
        return Result.success(bom);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('bom:update')")
    public Result<FurnitureBomVO> update(@PathVariable Long id, @Valid @RequestBody FurnitureBomRequest request) {
        FurnitureBomVO bom = service.update(id, request);
        AuditContext.setTargetId(id);
        return Result.success(bom);
    }

    @PostMapping("/{id}/activate")
    @PreAuthorize("hasAuthority('bom:activate')")
    public Result<FurnitureBomVO> activate(@PathVariable Long id) {
        FurnitureBomVO bom = service.activate(id);
        AuditContext.setTargetId(id);
        return Result.success(bom);
    }

    @PostMapping("/{id}/archive")
    @PreAuthorize("hasAuthority('bom:archive')")
    public Result<FurnitureBomVO> archive(@PathVariable Long id) {
        FurnitureBomVO bom = service.archive(id);
        AuditContext.setTargetId(id);
        return Result.success(bom);
    }

    @GetMapping("/products/{finishedItemId}/active")
    @PreAuthorize("hasAuthority('bom:list')")
    public Result<FurnitureBomVO> activeForProduct(@PathVariable Long finishedItemId) {
        return Result.success(service.activeForProduct(finishedItemId));
    }
}
