package com.example.erp.reports.vo;

import java.math.BigDecimal;

public record SalesReportDetailVO(
    String month,
    long orderCount,
    BigDecimal salesAmount,
    BigDecimal costAmount,
    BigDecimal grossProfit,
    BigDecimal grossMargin
) {}
