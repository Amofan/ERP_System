package com.example.erp.purchase.controller;

import com.example.erp.audit.AuditContext;
import com.example.erp.common.*;
import com.example.erp.purchase.dto.PurchaseOrderRequest;
import com.example.erp.purchase.service.PurchaseOrderService;
import com.example.erp.purchase.vo.PurchaseOrderVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Validated @RestController @RequestMapping("/api/purchase/orders") @RequiredArgsConstructor
public class PurchaseOrderController {
    private final PurchaseOrderService service;
    @GetMapping @PreAuthorize("hasAuthority('purchase:order:list')") public Result<PageResult<PurchaseOrderVO>> list(@Valid PageQuery q){return Result.success(service.list(q));}
    @GetMapping("/{id}") @PreAuthorize("hasAuthority('purchase:order:list')") public Result<PurchaseOrderVO> get(@PathVariable Long id){return Result.success(service.get(id));}
    @PostMapping @PreAuthorize("hasAuthority('purchase:order:create')") public Result<PurchaseOrderVO> create(@Valid @RequestBody PurchaseOrderRequest r){PurchaseOrderVO created=service.create(r);AuditContext.setTargetId(created.id());return Result.success(created);}
    @PutMapping("/{id}") @PreAuthorize("hasAuthority('purchase:order:update')") public Result<PurchaseOrderVO> update(@PathVariable Long id,@Valid @RequestBody PurchaseOrderRequest r){return Result.success(service.update(id,r));}
    @DeleteMapping("/{id}") @PreAuthorize("hasAuthority('purchase:order:delete')") public Result<Void> delete(@PathVariable Long id){service.delete(id);return Result.success();}
    @PostMapping("/{id}/approve") @PreAuthorize("hasAuthority('purchase:order:approve')") public Result<PurchaseOrderVO> approve(@PathVariable Long id){return Result.success(service.approve(id));}
    @PostMapping("/{id}/receive") @PreAuthorize("hasAuthority('purchase:order:receive')") public Result<PurchaseOrderVO> receive(@PathVariable Long id){return Result.success(service.receive(id));}
}
