package com.example.erp.reports.controller;

import com.example.erp.common.PageQuery;
import com.example.erp.common.PageResult;
import com.example.erp.common.Result;
import com.example.erp.reports.service.SalesReportService;
import com.example.erp.reports.vo.CategorySalesVO;
import com.example.erp.reports.vo.CustomerSalesRankVO;
import com.example.erp.reports.vo.SalesReportDetailVO;
import com.example.erp.reports.vo.SalesReportSummaryVO;
import com.example.erp.reports.vo.SalesTrendPointVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Validated
@RestController
@RequestMapping("/api/reports/sales")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('reports:sales:view')")
public class SalesReportController {
    private final SalesReportService service;

    @GetMapping("/summary")
    public Result<SalesReportSummaryVO> summary(@Valid PageQuery query) {
        return Result.success(service.summary(query));
    }

    @GetMapping("/trend")
    public Result<List<SalesTrendPointVO>> trend(@Valid PageQuery query) {
        return Result.success(service.trend(query));
    }

    @GetMapping("/category")
    public Result<List<CategorySalesVO>> category(@Valid PageQuery query) {
        return Result.success(service.category(query));
    }

    @GetMapping("/customer-top")
    public Result<List<CustomerSalesRankVO>> top(@Valid PageQuery query) {
        return Result.success(service.customerTop(query));
    }

    @GetMapping("/details")
    public Result<PageResult<SalesReportDetailVO>> details(@Valid PageQuery query) {
        return Result.success(service.details(query));
    }
}
