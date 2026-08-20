package com.example.erp.finance.vo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record ReceivableVO(
    Long id,
    String billNo,
    Long customerId,
    String customerName,
    BigDecimal receivableAmount,
    BigDecimal receivedAmount,
    BigDecimal outstandingAmount,
    LocalDate dueDate,
    String status,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {}
