package com.example.erp.sales.vo;

import java.math.BigDecimal;

public record SalesOrderItemVO(
    Long id,
    Long orderId,
    Long itemId,
    String sku,
    String productName,
    Integer quantity,
    BigDecimal unitPrice,
    BigDecimal discount,
    BigDecimal amount
) {}
