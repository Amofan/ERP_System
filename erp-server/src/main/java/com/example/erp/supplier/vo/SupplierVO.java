package com.example.erp.supplier.vo;

import java.time.LocalDateTime;

public record SupplierVO(
    Long id,
    String supplierCode,
    String supplierName,
    String supplierType,
    String contactName,
    String phone,
    String status,
    String address,
    String remark,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {}
