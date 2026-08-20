package com.example.erp.supplier.dto;

import com.example.erp.common.validation.ActiveStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record SupplierRequest(
    String supplierCode,
    @NotBlank(message = "供应商名称不能为空") String supplierName,
    String supplierType,
    @NotBlank(message = "联系人不能为空") String contactName,
    @NotBlank(message = "联系电话不能为空")
    @Pattern(regexp = "^(1[3-9]\\d{9}|0\\d{2,3}-?\\d{7,8})$", message = "联系电话格式不正确") String phone,
    ActiveStatus status, String address, String remark
) {}
