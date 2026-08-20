package com.example.erp.finance.vo;

import java.math.BigDecimal;

public record ReceivableStatisticsVO(
    BigDecimal total,
    BigDecimal monthAdded,
    BigDecimal received,
    BigDecimal overdue
) {}
