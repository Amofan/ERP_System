package com.example.erp.inventory.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record StockOperationRequest(@NotNull Long itemId, @NotNull @Min(1) Integer quantity, String businessNo, String remark) {}
