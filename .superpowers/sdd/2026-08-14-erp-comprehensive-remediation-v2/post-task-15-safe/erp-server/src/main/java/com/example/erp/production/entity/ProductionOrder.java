package com.example.erp.production.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.example.erp.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDate;

@Data @EqualsAndHashCode(callSuper = true) @TableName("production_order")
public class ProductionOrder extends BaseEntity {
    private String orderNo; private String productName; private Integer plannedQuantity; private LocalDate plannedStartDate;
    private LocalDate plannedEndDate; private String status; private String remark; private Long createdBy;
}
