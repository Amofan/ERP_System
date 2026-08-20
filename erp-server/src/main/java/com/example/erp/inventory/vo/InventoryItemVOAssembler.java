package com.example.erp.inventory.vo;

import com.example.erp.inventory.entity.InventoryItem;

public final class InventoryItemVOAssembler {
    private InventoryItemVOAssembler() {}

    public static InventoryItemVO from(InventoryItem item) {
        return new InventoryItemVO(
            item.getId(), item.getSku(), item.getProductName(), item.getItemType(), item.getCategory(), item.getModelCode(),
            item.getSeriesName(), item.getMaterial(), item.getColor(), item.getImageUrl(), item.getRowVersion(),
            item.getSpecification(), item.getUnit(), item.getUnitCost(), item.getQuantity(), item.getAvailableQuantity(), item.getWarningThreshold(),
            item.getStatus(), item.getCreatedAt(), item.getUpdatedAt()
        );
    }
}
