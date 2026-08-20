package com.example.erp.purchase.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

public record PurchaseOrderRequest(@NotNull Long supplierId, @NotNull @DecimalMin("0.01") BigDecimal totalAmount, @NotNull LocalDate orderDate, @NotNull LocalDate expectedArrivalDate, String remark) {}
