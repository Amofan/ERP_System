package com.example.erp.reports.vo;

import java.math.BigDecimal;

public record SalesReportSummaryVO(
    BigDecimal salesAmount,
    BigDecimal costAmount,
    BigDecimal grossProfit,
    BigDecimal grossMargin,
    long orderCount,
    BigDecimal averageOrderValue
) {}
