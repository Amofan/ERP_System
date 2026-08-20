package com.example.erp.customer.dto;

import jakarta.validation.constraints.NotBlank;

public record CustomerRequest(
    String customerCode,
    @NotBlank(message = "客户名称不能为空") String customerName,
    String customerType,
    @NotBlank(message = "联系人不能为空") String contactName,
    @NotBlank(message = "联系电话不能为空") String phone,
    String status, String address, String remark
) {}
