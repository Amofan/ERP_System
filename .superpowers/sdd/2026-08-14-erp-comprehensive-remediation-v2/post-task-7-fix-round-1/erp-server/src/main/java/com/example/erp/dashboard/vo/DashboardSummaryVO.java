package com.example.erp.dashboard.vo;

import java.math.BigDecimal;

public record DashboardSummaryVO(
    BigDecimal salesOrderAmount,
    BigDecimal purchaseOrderAmount,
    BigDecimal inventoryValue,
    BigDecimal receivableAmount,
    BigDecimal payableAmount,
    long productionOrderCount,
    BigDecimal salesMoM,
    boolean salesMoMAvailable,
    BigDecimal purchaseMoM,
    boolean purchaseMoMAvailable,
    BigDecimal inventoryMoM,
    boolean inventoryMoMAvailable,
    BigDecimal receivableMoM,
    boolean receivableMoMAvailable,
    BigDecimal payableMoM,
    boolean payableMoMAvailable,
    BigDecimal productionMoM,
    boolean productionMoMAvailable
) {}
