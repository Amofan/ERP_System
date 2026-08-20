package com.example.erp.inventory.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data @TableName("inventory_transaction")
public class InventoryTransaction {
    @TableId(type = IdType.AUTO) private Long id; private String sku; private String type; private Integer quantity;
    private String businessNo; private String remark; private Long operatorId; private LocalDateTime createdAt;
}
