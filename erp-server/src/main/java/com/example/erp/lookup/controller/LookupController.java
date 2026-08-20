package com.example.erp.lookup.controller;

import com.example.erp.common.Result;
import com.example.erp.common.vo.DictionaryOptionVO;
import com.example.erp.common.vo.LookupOptionVO;
import com.example.erp.lookup.service.LookupService;
import com.example.erp.lookup.vo.ProductLookupVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/lookups")
@RequiredArgsConstructor
public class LookupController {
    private final LookupService service;

    @GetMapping("/customers")
    @PreAuthorize("hasAnyAuthority('sales:order:list','reports:sales:view')")
    public Result<List<LookupOptionVO>> customers(@RequestParam(required = false) String keyword) {
        return Result.success(service.customers(keyword));
    }

    @GetMapping("/suppliers")
    @PreAuthorize("hasAuthority('purchase:order:list')")
    public Result<List<LookupOptionVO>> suppliers(@RequestParam(required = false) String keyword) {
        return Result.success(service.suppliers(keyword));
    }

    @GetMapping("/products")
    @PreAuthorize("hasAnyAuthority('sales:order:list','inventory:item:list','production:order:list')")
    public Result<List<ProductLookupVO>> products(@RequestParam(required = false) String keyword) {
        return Result.success(service.products(keyword));
    }

    @GetMapping("/finished-products")
    @PreAuthorize("hasAnyAuthority('sales:order:list','bom:list')")
    public Result<List<ProductLookupVO>> finishedProducts(@RequestParam(required = false) String keyword) {
        return Result.success(service.finishedProducts(keyword));
    }

    @GetMapping("/production-materials")
    @PreAuthorize("hasAuthority('bom:list')")
    public Result<List<ProductLookupVO>> productionMaterials(@RequestParam(required = false) String keyword) {
        return Result.success(service.productionMaterials(keyword));
    }

    @GetMapping("/roles")
    @PreAuthorize("hasAuthority('system:user:list')")
    public Result<List<LookupOptionVO>> roles(@RequestParam(required = false) String keyword) {
        return Result.success(service.roles(keyword));
    }

    @GetMapping("/departments")
    @PreAuthorize("hasAuthority('system:user:list')")
    public Result<List<LookupOptionVO>> departments(@RequestParam(required = false) String keyword) {
        return Result.success(service.departments(keyword));
    }

    @GetMapping("/categories")
    @PreAuthorize("hasAnyAuthority('inventory:item:list','reports:sales:view')")
    public Result<List<DictionaryOptionVO>> categories(@RequestParam(required = false) String keyword) {
        return Result.success(service.categories(keyword));
    }

    @GetMapping("/salespersons")
    @PreAuthorize("hasAuthority('reports:sales:view')")
    public Result<List<LookupOptionVO>> salespersons(@RequestParam(required = false) String keyword) {
        return Result.success(service.salespersons(keyword));
    }
}
