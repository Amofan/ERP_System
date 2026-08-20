package com.example.erp.customer.vo;

import java.time.LocalDateTime;

public record CustomerVO(
    Long id,
    String customerCode,
    String customerName,
    String customerType,
    String contactName,
    String phone,
    String status,
    String address,
    String remark,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {}
