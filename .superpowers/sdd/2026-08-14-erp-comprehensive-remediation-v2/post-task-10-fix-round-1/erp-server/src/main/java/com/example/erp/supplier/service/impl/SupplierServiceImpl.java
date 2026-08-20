package com.example.erp.supplier.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.erp.common.BusinessException;
import com.example.erp.common.OrderNumbers;
import com.example.erp.common.PageQuery;
import com.example.erp.common.PageResult;
import com.example.erp.common.vo.PageVOMapper;
import com.example.erp.common.validation.ActiveStatus;
import com.example.erp.supplier.dto.SupplierRequest;
import com.example.erp.supplier.entity.Supplier;
import com.example.erp.supplier.mapper.SupplierMapper;
import com.example.erp.supplier.service.SupplierService;
import com.example.erp.supplier.vo.SupplierVO;
import com.example.erp.supplier.vo.SupplierVOAssembler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.jdbc.core.JdbcTemplate;

@Service
@RequiredArgsConstructor
public class SupplierServiceImpl implements SupplierService {
    private final SupplierMapper mapper;
    private final JdbcTemplate jdbc;
    public PageResult<SupplierVO> list(PageQuery query) {
        LambdaQueryWrapper<Supplier> wrapper = new LambdaQueryWrapper<Supplier>()
            .like(has(query.getSupplierCode()), Supplier::getSupplierCode, query.getSupplierCode())
            .like(has(query.getSupplierName()), Supplier::getSupplierName, query.getSupplierName())
            .like(has(query.getSupplierType()), Supplier::getSupplierType, query.getSupplierType())
            .and(has(query.getKeyword()), nested -> nested.like(Supplier::getSupplierCode, query.getKeyword()).or().like(Supplier::getSupplierName, query.getKeyword()))
            .eq(has(query.getStatus()), Supplier::getStatus, query.getStatus()).orderByAsc(Supplier::getSupplierCode);
        return PageVOMapper.map(PageResult.of(mapper.selectPage(new Page<>(query.getPage(), query.getPageSize()), wrapper)), SupplierVOAssembler::from);
    }
    public SupplierVO get(Long id) { return SupplierVOAssembler.from(required(id)); }
    @Transactional public SupplierVO create(SupplierRequest request) { Supplier supplier = new Supplier(); apply(supplier, request, true); mapper.insert(supplier); return SupplierVOAssembler.from(supplier); }
    @Transactional public SupplierVO update(Long id, SupplierRequest request) { Supplier supplier = required(id); apply(supplier, request, false); mapper.updateById(supplier); return SupplierVOAssembler.from(supplier); }
    @Transactional public void delete(Long id) { required(id);Integer references=jdbc.queryForObject("SELECT COUNT(*) FROM purchase_order WHERE supplier_id=?",Integer.class,id);if(references!=null&&references>0)throw new BusinessException(409,"供应商已被业务单据引用，不能删除");mapper.deleteById(id); }
    @Transactional public SupplierVO setStatus(Long id, String status) { Supplier supplier = required(id); supplier.setStatus(status); mapper.updateById(supplier); return SupplierVOAssembler.from(supplier); }

    private void apply(Supplier supplier, SupplierRequest request, boolean creating) {
        if (creating) supplier.setSupplierCode(has(request.supplierCode()) ? request.supplierCode() : OrderNumbers.next("S"));
        else if (has(request.supplierCode())) supplier.setSupplierCode(request.supplierCode());
        supplier.setSupplierName(request.supplierName()); supplier.setSupplierType(request.supplierType());
        supplier.setContactName(request.contactName()); supplier.setPhone(request.phone());
        supplier.setAddress(request.address()); supplier.setRemark(request.remark());
        if (request.status() != null) supplier.setStatus(request.status().name());
        else if (creating) supplier.setStatus(ActiveStatus.ACTIVE.name());
    }
    private Supplier required(Long id) { Supplier value = mapper.selectById(id); if (value == null) throw new BusinessException("供应商不存在"); return value; }
    private boolean has(String value) { return value != null && !value.isBlank(); }
}
