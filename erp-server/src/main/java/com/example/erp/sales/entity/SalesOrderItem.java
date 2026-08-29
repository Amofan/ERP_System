package com.example.erp.sales.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.example.erp.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sales_order_item")
public class SalesOrderItem extends BaseEntity {
    private Long orderId;
    private Long itemId;
    private String productNameSnapshot;
    private String skuSnapshot;
    private String modelCodeSnapshot;
    private String seriesNameSnapshot;
    private String materialSnapshot;
    private String colorSnapshot;
    private String specificationSnapshot;
    private String imageUrlSnapshot;
    private Integer quantity;
    private BigDecimal unitPrice;
    private BigDecimal discount;
    private BigDecimal amount;
}
