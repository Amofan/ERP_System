package com.example.erp.sales.vo;

import com.example.erp.sales.entity.SalesOrder;
import java.util.List;

public final class SalesOrderVOAssembler {
    private SalesOrderVOAssembler() {}

    public static SalesOrderVO from(SalesOrder order) {
        return from(order, List.of());
    }

    public static SalesOrderVO from(SalesOrder order, List<SalesOrderItemVO> items) {
        return new SalesOrderVO(
            order.getId(), order.getOrderNo(), order.getCustomerId(), order.getCustomerName(),
            order.getTotalAmount(), order.getOrderDate(), order.getDeliveryDate(), order.getStatus(),
            order.getRemark(), order.getCreatedBy(), order.getCreatedAt(), order.getUpdatedAt(), items
        );
    }
}
