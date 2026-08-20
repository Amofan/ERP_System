package com.example.erp.supplier.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.example.erp.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data @EqualsAndHashCode(callSuper = true) @TableName("supplier")
public class Supplier extends BaseEntity {
    private String supplierCode; private String supplierName; private String supplierType;
    private String contactName; private String phone; private String status; private String address; private String remark;
}
