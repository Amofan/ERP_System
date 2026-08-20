package com.example.erp.dashboard.controller;

import com.example.erp.common.Result;
import com.example.erp.dashboard.service.DashboardService;
import com.example.erp.dashboard.vo.DashboardSummaryVO;
import com.example.erp.dashboard.vo.DashboardTodoVO;
import com.example.erp.dashboard.vo.DashboardTrendPointVO;
import com.example.erp.dashboard.vo.InventoryAlertVO;
import com.example.erp.dashboard.vo.ProductSalesRatioVO;
import com.example.erp.dashboard.vo.RecentDocumentVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class DashboardController {
    private final DashboardService service;

    @GetMapping("/summary")
    public Result<DashboardSummaryVO> summary() {
        return Result.success(service.summary());
    }

    @GetMapping("/sales-trend")
    public Result<List<DashboardTrendPointVO>> trend(@RequestParam(defaultValue = "6m") String range) {
        return Result.success(service.salesTrend(range));
    }

    @GetMapping("/product-sales-ratio")
    public Result<List<ProductSalesRatioVO>> ratio() {
        return Result.success(service.productSalesRatio());
    }

    @GetMapping("/todo-list")
    public Result<List<DashboardTodoVO>> todo() {
        return Result.success(service.todoList());
    }

    @GetMapping("/recent-documents")
    public Result<List<RecentDocumentVO>> recent() {
        return Result.success(service.recentDocuments());
    }

    @GetMapping("/inventory-alerts")
    public Result<List<InventoryAlertVO>> alerts() {
        return Result.success(service.inventoryAlerts());
    }
}
