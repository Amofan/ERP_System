package com.example.erp.supplier.dto;

import jakarta.validation.constraints.NotBlank;

public record SupplierRequest(
    String supplierCode,
    @NotBlank(message = "供应商名称不能为空") String supplierName,
    String supplierType,
    @NotBlank(message = "联系人不能为空") String contactName,
    @NotBlank(message = "联系电话不能为空") String phone,
    String status, String address, String remark
) {}
