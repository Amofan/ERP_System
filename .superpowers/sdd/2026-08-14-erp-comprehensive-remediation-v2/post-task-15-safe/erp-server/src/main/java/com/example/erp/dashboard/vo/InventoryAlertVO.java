package com.example.erp.dashboard.vo;

public record InventoryAlertVO(
    Long id,
    String sku,
    String productName,
    int availableQuantity,
    String status
) {}
