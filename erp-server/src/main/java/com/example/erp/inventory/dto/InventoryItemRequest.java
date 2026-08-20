package com.example.erp.inventory.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record InventoryItemRequest(
    @NotBlank @Size(max = 100) String sku,
    @NotBlank @Size(max = 200) String productName,
    @NotBlank @Size(max = 30) String itemType,
    @Size(max = 100) String category,
    @Size(max = 100) String modelCode,
    @Size(max = 100) String seriesName,
    @Size(max = 200) String material,
    @Size(max = 100) String color,
    @Size(max = 200) String specification,
    @NotBlank @Size(max = 20) String unit,
    @DecimalMin("0.00") BigDecimal unitCost,
    @Min(0) Integer warningThreshold,
    @Size(max = 500) String imageUrl,
    @Min(0) Integer rowVersion
) {}
