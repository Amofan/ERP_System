package com.example.erp.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.example.erp.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;

@Data @EqualsAndHashCode(callSuper = true) @TableName("inventory_item")
public class InventoryItem extends BaseEntity {
    private String sku; private String productName; private String itemType; private String category; private String modelCode;
    private String seriesName; private String material; private String color; private String imageUrl; private Integer rowVersion;
    private String specification; private String unit; private BigDecimal unitCost;
    private Integer quantity; private Integer availableQuantity; private Integer warningThreshold; private String status;
}
