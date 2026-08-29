package com.example.erp.bom.service;

import com.example.erp.bom.dto.ProductBomRequest;
import com.example.erp.bom.vo.ProductBomVO;
import com.example.erp.common.PageQuery;
import com.example.erp.common.PageResult;

public interface ProductBomService {
    PageResult<ProductBomVO> list(PageQuery query);
    ProductBomVO get(Long id);
    ProductBomVO create(ProductBomRequest request);
    ProductBomVO update(Long id, ProductBomRequest request);
    ProductBomVO activate(Long id);
    ProductBomVO archive(Long id);
    ProductBomVO activeForProduct(Long finishedItemId);
}
