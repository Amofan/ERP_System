package com.example.erp.sales.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.example.erp.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data @EqualsAndHashCode(callSuper = true) @TableName("sales_order")
public class SalesOrder extends BaseEntity {
    private String orderNo; private Long customerId; private BigDecimal totalAmount; private LocalDate orderDate;
    private LocalDate deliveryDate; private String status; private String remark; private Long createdBy;
    @TableField(exist = false) private String customerName;
    @TableField(exist = false) private List<SalesOrderItem> items;
}
