package com.example.erp.customer.dto;

import com.example.erp.common.validation.ActiveStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CustomerRequest(
    String customerCode,
    @NotBlank(message = "客户名称不能为空") String customerName,
    String customerType,
    @NotBlank(message = "联系人不能为空") String contactName,
    @NotBlank(message = "联系电话不能为空")
    @Pattern(regexp = "^(1[3-9]\\d{9}|0\\d{2,3}-?\\d{7,8})$", message = "联系电话格式不正确") String phone,
    ActiveStatus status, String address, String remark
) {}
