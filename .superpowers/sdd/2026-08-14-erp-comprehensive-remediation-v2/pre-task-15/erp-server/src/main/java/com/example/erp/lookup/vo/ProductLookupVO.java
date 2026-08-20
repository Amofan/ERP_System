package com.example.erp.lookup.vo;

import java.math.BigDecimal;

public record ProductLookupVO(
    Long value,
    String label,
    String code,
    BigDecimal unitCost,
    int availableQuantity,
    String category,
    boolean disabled
) {}
