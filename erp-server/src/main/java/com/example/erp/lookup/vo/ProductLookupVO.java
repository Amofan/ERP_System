package com.example.erp.lookup.vo;

import java.math.BigDecimal;

public record ProductLookupVO(
    Long value,
    String label,
    String code,
    BigDecimal unitCost,
    int availableQuantity,
    String category,
    String itemType,
    String modelCode,
    String seriesName,
    String material,
    String color,
    String specification,
    String imageUrl,
    String unit,
    boolean disabled
) {}
