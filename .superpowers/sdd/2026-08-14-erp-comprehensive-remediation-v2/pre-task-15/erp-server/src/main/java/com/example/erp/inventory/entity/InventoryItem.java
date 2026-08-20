package com.example.erp.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.example.erp.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data @EqualsAndHashCode(callSuper = true) @TableName("inventory_item")
public class InventoryItem extends BaseEntity {
    private String sku; private String productName; private String category; private String specification; private String unit;
    private Integer quantity; private Integer availableQuantity; private Integer warningThreshold; private String status;
}
