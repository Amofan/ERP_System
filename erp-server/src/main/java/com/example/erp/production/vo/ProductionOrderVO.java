package com.example.erp.production.vo;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record ProductionOrderVO(
    Long id,
    String orderNo,
    String productName,
    Integer plannedQuantity,
    LocalDate plannedStartDate,
    LocalDate plannedEndDate,
    String status,
    String remark,
    Long createdBy,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {}
