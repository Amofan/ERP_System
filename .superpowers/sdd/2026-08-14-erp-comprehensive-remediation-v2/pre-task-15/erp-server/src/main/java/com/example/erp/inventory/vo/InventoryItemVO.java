package com.example.erp.inventory.vo;

import java.time.LocalDateTime;

public record InventoryItemVO(
    Long id,
    String sku,
    String productName,
    String category,
    String specification,
    String unit,
    Integer quantity,
    Integer availableQuantity,
    Integer warningThreshold,
    String status,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {}
