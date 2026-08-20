package com.example.erp.purchase.service;

import com.example.erp.common.PageQuery;
import com.example.erp.common.PageResult;
import com.example.erp.purchase.dto.PurchaseOrderRequest;
import com.example.erp.purchase.vo.PurchaseOrderVO;

public interface PurchaseOrderService {
    PageResult<PurchaseOrderVO> list(PageQuery query);
    PurchaseOrderVO get(Long id);
    PurchaseOrderVO create(PurchaseOrderRequest request);
    PurchaseOrderVO update(Long id, PurchaseOrderRequest request);
    void delete(Long id);
    PurchaseOrderVO approve(Long id);
    PurchaseOrderVO receive(Long id);
}
