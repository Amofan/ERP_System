package com.example.erp.reports.vo;

import java.math.BigDecimal;

public record SalesTrendPointVO(
    String month,
    long orderCount,
    BigDecimal salesAmount,
    BigDecimal costAmount
) {}
