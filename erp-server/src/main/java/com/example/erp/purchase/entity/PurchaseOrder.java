package com.example.erp.purchase.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.example.erp.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data @EqualsAndHashCode(callSuper = true) @TableName("purchase_order")
public class PurchaseOrder extends BaseEntity {
    private String orderNo; private Long supplierId; private BigDecimal totalAmount; private LocalDate orderDate;
    private LocalDate expectedArrivalDate; private String status; private String remark; private Long createdBy;
    @TableField(exist = false) private String supplierName;
}
