package com.example.erp.purchase.vo;

import com.example.erp.purchase.entity.PurchaseOrder;

public final class PurchaseOrderVOAssembler {
    private PurchaseOrderVOAssembler() {}

    public static PurchaseOrderVO from(PurchaseOrder order) {
        return new PurchaseOrderVO(
            order.getId(), order.getOrderNo(), order.getSupplierId(), order.getSupplierName(),
            order.getTotalAmount(), order.getOrderDate(), order.getExpectedArrivalDate(), order.getStatus(),
            order.getRemark(), order.getCreatedBy(), order.getCreatedAt(), order.getUpdatedAt()
        );
    }
}
