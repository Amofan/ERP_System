package com.example.erp.customer.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.example.erp.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data @EqualsAndHashCode(callSuper = true) @TableName("customer")
public class Customer extends BaseEntity {
    private String customerCode; private String customerName; private String customerType;
    private String contactName; private String phone; private String status; private String address; private String remark;
}
