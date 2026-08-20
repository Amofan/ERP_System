package com.example.erp.inventory.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record InventoryItemVO(
    Long id,
    String sku,
    String productName,
    String itemType,
    String category,
    String modelCode,
    String seriesName,
    String material,
    String color,
    String imageUrl,
    Integer rowVersion,
    String specification,
    String unit,
    BigDecimal unitCost,
    Integer quantity,
    Integer availableQuantity,
    Integer warningThreshold,
    String status,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {}
