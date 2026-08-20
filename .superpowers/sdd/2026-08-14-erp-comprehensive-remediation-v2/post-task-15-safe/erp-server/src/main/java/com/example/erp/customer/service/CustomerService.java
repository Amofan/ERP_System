package com.example.erp.customer.service;
import com.example.erp.common.PageQuery; import com.example.erp.common.PageResult; import com.example.erp.customer.dto.CustomerRequest; import com.example.erp.customer.vo.CustomerVO;
public interface CustomerService { PageResult<CustomerVO> list(PageQuery q); CustomerVO get(Long id); CustomerVO create(CustomerRequest r); CustomerVO update(Long id,CustomerRequest r); void delete(Long id); CustomerVO setStatus(Long id,String status); }
