package com.example.erp.common;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;

@Data
public class PageQuery {
    @Min(1) private long page = 1;
    @Min(1) @Max(100) private long pageSize = 10;
    private String keyword;
    private String status;
    private String orderNo;
    private String billNo;
    private String customerName;
    private String supplierName;
    private String sku;
    private String productName;
    private String category;
    private String itemType;
    private String seriesName;
    private String customerCode;
    private String customerType;
    private String supplierCode;
    private String supplierType;
    private String username;
    private String realName;
    private String phone;
    private Long customerId;
    private Long finishedItemId;
    private String customer;
    private Long salespersonId;
    private String salesperson;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) private LocalDate startDate;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) private LocalDate endDate;
}
