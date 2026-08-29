package com.example.erp.bom.controller;

import com.example.erp.audit.AuditContext;
import com.example.erp.bom.dto.ProductBomRequest;
import com.example.erp.bom.service.ProductBomService;
import com.example.erp.bom.vo.ProductBomVO;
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
public class ProductBomController {
    private final ProductBomService service;

    @GetMapping
    @PreAuthorize("hasAuthority('bom:list')")
    public Result<PageResult<ProductBomVO>> list(@Valid PageQuery query) { return Result.success(service.list(query)); }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('bom:list')")
    public Result<ProductBomVO> get(@PathVariable Long id) { return Result.success(service.get(id)); }

    @PostMapping
    @PreAuthorize("hasAuthority('bom:create')")
    public Result<ProductBomVO> create(@Valid @RequestBody ProductBomRequest request) {
        ProductBomVO bom = service.create(request);
        AuditContext.setTargetId(bom.id());
        return Result.success(bom);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('bom:update')")
    public Result<ProductBomVO> update(@PathVariable Long id, @Valid @RequestBody ProductBomRequest request) {
        ProductBomVO bom = service.update(id, request);
        AuditContext.setTargetId(id);
        return Result.success(bom);
    }

    @PostMapping("/{id}/activate")
    @PreAuthorize("hasAuthority('bom:activate')")
    public Result<ProductBomVO> activate(@PathVariable Long id) {
        ProductBomVO bom = service.activate(id);
        AuditContext.setTargetId(id);
        return Result.success(bom);
    }

    @PostMapping("/{id}/archive")
    @PreAuthorize("hasAuthority('bom:archive')")
    public Result<ProductBomVO> archive(@PathVariable Long id) {
        ProductBomVO bom = service.archive(id);
        AuditContext.setTargetId(id);
        return Result.success(bom);
    }

    @GetMapping("/products/{finishedItemId}/active")
    @PreAuthorize("hasAuthority('bom:list')")
    public Result<ProductBomVO> activeForProduct(@PathVariable Long finishedItemId) {
        return Result.success(service.activeForProduct(finishedItemId));
    }
}
