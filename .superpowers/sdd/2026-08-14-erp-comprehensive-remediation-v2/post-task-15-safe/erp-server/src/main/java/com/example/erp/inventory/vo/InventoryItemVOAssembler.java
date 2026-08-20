package com.example.erp.inventory.vo;

import com.example.erp.inventory.entity.InventoryItem;

public final class InventoryItemVOAssembler {
    private InventoryItemVOAssembler() {}

    public static InventoryItemVO from(InventoryItem item) {
        return new InventoryItemVO(
            item.getId(), item.getSku(), item.getProductName(), item.getCategory(), item.getSpecification(),
            item.getUnit(), item.getQuantity(), item.getAvailableQuantity(), item.getWarningThreshold(),
            item.getStatus(), item.getCreatedAt(), item.getUpdatedAt()
        );
    }
}
