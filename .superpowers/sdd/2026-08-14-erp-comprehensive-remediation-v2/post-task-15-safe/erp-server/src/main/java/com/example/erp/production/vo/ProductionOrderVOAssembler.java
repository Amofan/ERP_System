package com.example.erp.production.vo;

import com.example.erp.production.entity.ProductionOrder;

public final class ProductionOrderVOAssembler {
    private ProductionOrderVOAssembler() {}

    public static ProductionOrderVO from(ProductionOrder order) {
        return new ProductionOrderVO(
            order.getId(), order.getOrderNo(), order.getProductName(), order.getPlannedQuantity(),
            order.getPlannedStartDate(), order.getPlannedEndDate(), order.getStatus(), order.getRemark(),
            order.getCreatedBy(), order.getCreatedAt(), order.getUpdatedAt()
        );
    }
}
