package com.example.erp.common.dto;

import jakarta.validation.constraints.NotBlank;

public record PartyRequest(
    @NotBlank(message = "编码不能为空") String code, @NotBlank(message = "名称不能为空") String name, String type,
    @NotBlank(message = "联系人不能为空") String contactName, @NotBlank(message = "联系电话不能为空") String phone,
    String status, String address, String remark
) {}
