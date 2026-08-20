package com.example.erp.supplier.service;
import com.example.erp.common.PageQuery; import com.example.erp.common.PageResult; import com.example.erp.supplier.dto.SupplierRequest; import com.example.erp.supplier.vo.SupplierVO;
public interface SupplierService { PageResult<SupplierVO> list(PageQuery q); SupplierVO get(Long id); SupplierVO create(SupplierRequest r); SupplierVO update(Long id,SupplierRequest r); void delete(Long id); SupplierVO setStatus(Long id,String status); }
