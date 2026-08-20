package com.example.erp.customer.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.erp.common.BusinessException;
import com.example.erp.common.OrderNumbers;
import com.example.erp.common.PageQuery;
import com.example.erp.common.PageResult;
import com.example.erp.common.vo.PageVOMapper;
import com.example.erp.common.validation.ActiveStatus;
import com.example.erp.customer.dto.CustomerRequest;
import com.example.erp.customer.entity.Customer;
import com.example.erp.customer.mapper.CustomerMapper;
import com.example.erp.customer.service.CustomerService;
import com.example.erp.customer.vo.CustomerVO;
import com.example.erp.customer.vo.CustomerVOAssembler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.jdbc.core.JdbcTemplate;

@Service
@RequiredArgsConstructor
public class CustomerServiceImpl implements CustomerService {
    private final CustomerMapper mapper;
    private final JdbcTemplate jdbc;

    public PageResult<CustomerVO> list(PageQuery query) {
        LambdaQueryWrapper<Customer> wrapper = new LambdaQueryWrapper<Customer>()
            .like(has(query.getCustomerCode()), Customer::getCustomerCode, query.getCustomerCode())
            .like(has(query.getCustomerName()), Customer::getCustomerName, query.getCustomerName())
            .like(has(query.getCustomerType()), Customer::getCustomerType, query.getCustomerType())
            .and(has(query.getKeyword()), nested -> nested.like(Customer::getCustomerCode, query.getKeyword()).or().like(Customer::getCustomerName, query.getKeyword()))
            .eq(has(query.getStatus()), Customer::getStatus, query.getStatus()).orderByAsc(Customer::getCustomerCode);
        return PageVOMapper.map(PageResult.of(mapper.selectPage(new Page<>(query.getPage(), query.getPageSize()), wrapper)), CustomerVOAssembler::from);
    }
    public CustomerVO get(Long id) { return CustomerVOAssembler.from(required(id)); }
    @Transactional public CustomerVO create(CustomerRequest request) { Customer customer = new Customer(); apply(customer, request, true); mapper.insert(customer); return CustomerVOAssembler.from(customer); }
    @Transactional public CustomerVO update(Long id, CustomerRequest request) { Customer customer = required(id); apply(customer, request, false); mapper.updateById(customer); return CustomerVOAssembler.from(customer); }
    @Transactional public void delete(Long id) { required(id); Integer references=jdbc.queryForObject("SELECT (SELECT COUNT(*) FROM sales_order WHERE customer_id=?) + (SELECT COUNT(*) FROM receivable WHERE customer_id=?)",Integer.class,id,id);if(references!=null&&references>0)throw new BusinessException(409,"客户已被业务单据引用，不能删除");mapper.deleteById(id); }
    @Transactional public CustomerVO setStatus(Long id, String status) { Customer customer = required(id); customer.setStatus(status); mapper.updateById(customer); return CustomerVOAssembler.from(customer); }

    private void apply(Customer customer, CustomerRequest request, boolean creating) {
        if (creating) customer.setCustomerCode(has(request.customerCode()) ? request.customerCode() : OrderNumbers.next("C"));
        else if (has(request.customerCode())) customer.setCustomerCode(request.customerCode());
        customer.setCustomerName(request.customerName()); customer.setCustomerType(request.customerType());
        customer.setContactName(request.contactName()); customer.setPhone(request.phone());
        customer.setAddress(request.address()); customer.setRemark(request.remark());
        if (request.status() != null) customer.setStatus(request.status().name());
        else if (creating) customer.setStatus(ActiveStatus.ACTIVE.name());
    }
    private Customer required(Long id) { Customer value = mapper.selectById(id); if (value == null) throw new BusinessException("客户不存在"); return value; }
    private boolean has(String value) { return value != null && !value.isBlank(); }
}
