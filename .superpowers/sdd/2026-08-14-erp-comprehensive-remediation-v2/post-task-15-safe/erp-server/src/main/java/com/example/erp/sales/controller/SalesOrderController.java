package com.example.erp.sales.controller;

import com.example.erp.audit.AuditContext;
import com.example.erp.common.PageQuery;
import com.example.erp.common.PageResult;
import com.example.erp.common.Result;
import com.example.erp.sales.dto.SalesOrderRequest;
import com.example.erp.sales.service.SalesOrderService;
import com.example.erp.sales.vo.SalesOrderVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Validated
@RestController
@RequestMapping("/api/sales/orders")
@RequiredArgsConstructor
public class SalesOrderController {
    private final SalesOrderService service;

    @GetMapping
    @PreAuthorize("hasAuthority('sales:order:list')")
    public Result<PageResult<SalesOrderVO>> list(@Valid PageQuery q) { return Result.success(service.list(q)); }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('sales:order:list')")
    public Result<SalesOrderVO> get(@PathVariable Long id) { return Result.success(service.get(id)); }

    @PostMapping
    @PreAuthorize("hasAuthority('sales:order:create')")
    public Result<SalesOrderVO> create(@Valid @RequestBody SalesOrderRequest r) {
        SalesOrderVO created = service.create(r);
        AuditContext.setTargetId(created.id());
        return Result.success(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('sales:order:update')")
    public Result<SalesOrderVO> update(@PathVariable Long id, @Valid @RequestBody SalesOrderRequest r) { return Result.success(service.update(id, r)); }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('sales:order:delete')")
    public Result<Void> delete(@PathVariable Long id) { service.delete(id); return Result.success(); }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAuthority('sales:order:approve')")
    public Result<SalesOrderVO> approve(@PathVariable Long id) { return Result.success(service.approve(id)); }

    @PostMapping("/{id}/ship")
    @PreAuthorize("hasAuthority('sales:order:ship')")
    public Result<SalesOrderVO> ship(@PathVariable Long id) { return Result.success(service.ship(id)); }
}
