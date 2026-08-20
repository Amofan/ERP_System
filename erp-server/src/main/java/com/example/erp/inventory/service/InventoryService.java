package com.example.erp.inventory.service;

import com.example.erp.common.PageQuery;
import com.example.erp.common.PageResult;
import com.example.erp.inventory.dto.StockOperationRequest;
import com.example.erp.inventory.dto.InventoryItemRequest;
import com.example.erp.inventory.vo.InventoryItemVO;

public interface InventoryService {
    PageResult<InventoryItemVO> list(PageQuery query);
    InventoryItemVO get(Long id);
    InventoryItemVO create(InventoryItemRequest request);
    InventoryItemVO update(Long id, InventoryItemRequest request);
    PageResult<InventoryItemVO> alerts(PageQuery query);
    InventoryItemVO stockIn(StockOperationRequest request);
    InventoryItemVO stockOut(StockOperationRequest request);
}
