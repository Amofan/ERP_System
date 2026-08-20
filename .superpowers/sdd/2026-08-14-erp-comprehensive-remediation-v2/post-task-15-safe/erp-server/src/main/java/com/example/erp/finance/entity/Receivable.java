package com.example.erp.finance.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.example.erp.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data @EqualsAndHashCode(callSuper = true) @TableName("receivable")
public class Receivable extends BaseEntity {
    private String billNo; private Long customerId; private BigDecimal receivableAmount; private BigDecimal receivedAmount;
    private BigDecimal outstandingAmount; private LocalDate dueDate; private String status;
    @TableField(exist = false) private String customerName;
}
