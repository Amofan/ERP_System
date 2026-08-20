package com.example.erp.purchase.vo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record PurchaseOrderVO(
    Long id,
    String orderNo,
    Long supplierId,
    String supplierName,
    BigDecimal totalAmount,
    LocalDate orderDate,
    LocalDate expectedArrivalDate,
    String status,
    String remark,
    Long createdBy,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {}
