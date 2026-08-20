package com.example.erp.sales.vo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record SalesOrderVO(
    Long id,
    String orderNo,
    Long customerId,
    String customerName,
    BigDecimal totalAmount,
    LocalDate orderDate,
    LocalDate deliveryDate,
    String status,
    String remark,
    Long createdBy,
    LocalDateTime createdAt,
    LocalDateTime updatedAt,
    List<SalesOrderItemVO> items
) {
    public SalesOrderVO {
        items = items == null ? List.of() : List.copyOf(items);
    }
}
