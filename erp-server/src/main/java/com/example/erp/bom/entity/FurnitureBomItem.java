package com.example.erp.bom.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.example.erp.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("furniture_bom_item")
public class FurnitureBomItem extends BaseEntity {
    private Long bomId;
    private Long materialItemId;
    private BigDecimal quantity;
    private BigDecimal lossRate;
    private String unit;
    private Integer sequenceNo;
}
