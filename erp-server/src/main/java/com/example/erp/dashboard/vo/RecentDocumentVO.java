package com.example.erp.dashboard.vo;

import java.math.BigDecimal;
import java.time.LocalDate;

public record RecentDocumentVO(
    Long id,
    String orderNo,
    String customerName,
    BigDecimal totalAmount,
    LocalDate orderDate,
    LocalDate deliveryDate,
    String status
) {}
