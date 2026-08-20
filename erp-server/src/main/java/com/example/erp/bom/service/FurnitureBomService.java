package com.example.erp.bom.service;

import com.example.erp.bom.dto.FurnitureBomRequest;
import com.example.erp.bom.vo.FurnitureBomVO;
import com.example.erp.common.PageQuery;
import com.example.erp.common.PageResult;

public interface FurnitureBomService {
    PageResult<FurnitureBomVO> list(PageQuery query);
    FurnitureBomVO get(Long id);
    FurnitureBomVO create(FurnitureBomRequest request);
    FurnitureBomVO update(Long id, FurnitureBomRequest request);
    FurnitureBomVO activate(Long id);
    FurnitureBomVO archive(Long id);
    FurnitureBomVO activeForProduct(Long finishedItemId);
}
