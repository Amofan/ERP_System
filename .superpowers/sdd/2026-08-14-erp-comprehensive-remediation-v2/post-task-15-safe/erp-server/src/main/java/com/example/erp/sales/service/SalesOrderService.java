package com.example.erp.sales.service;

import com.example.erp.common.PageQuery;
import com.example.erp.common.PageResult;
import com.example.erp.sales.dto.SalesOrderRequest;
import com.example.erp.sales.vo.SalesOrderVO;

public interface SalesOrderService {
    PageResult<SalesOrderVO> list(PageQuery query);
    SalesOrderVO get(Long id);
    SalesOrderVO create(SalesOrderRequest request);
    SalesOrderVO update(Long id, SalesOrderRequest request);
    void delete(Long id);
    SalesOrderVO approve(Long id);
    SalesOrderVO ship(Long id);
}
