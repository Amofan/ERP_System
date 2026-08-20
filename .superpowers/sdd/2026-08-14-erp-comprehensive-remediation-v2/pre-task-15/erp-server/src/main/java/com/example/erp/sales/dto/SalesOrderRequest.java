package com.example.erp.sales.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record SalesOrderRequest(@NotNull Long customerId, @NotNull LocalDate orderDate, @NotNull LocalDate deliveryDate, String remark, @NotEmpty(message = "至少添加一个商品") List<@Valid Item> items) {
    public record Item(@NotNull Long itemId, @NotNull @Min(1) Integer quantity, @NotNull @DecimalMin("0.01") BigDecimal unitPrice, @NotNull @DecimalMin("0.01") @DecimalMax("100") BigDecimal discount) {}
}
