package com.example.erp.purchase.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.erp.common.BusinessException; import com.example.erp.common.OrderNumbers; import com.example.erp.common.PageQuery; import com.example.erp.common.PageResult;
import com.example.erp.common.CurrentUser;
import com.example.erp.common.vo.PageVOMapper;
import com.example.erp.purchase.dto.PurchaseOrderRequest; import com.example.erp.purchase.entity.PurchaseOrder; import com.example.erp.purchase.mapper.PurchaseOrderMapper; import com.example.erp.purchase.service.PurchaseOrderService; import com.example.erp.supplier.mapper.SupplierMapper;
import com.example.erp.purchase.vo.PurchaseOrderVO;
import com.example.erp.purchase.vo.PurchaseOrderVOAssembler;
import lombok.RequiredArgsConstructor; import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;

@Service @RequiredArgsConstructor
public class PurchaseOrderServiceImpl implements PurchaseOrderService {
    private final PurchaseOrderMapper mapper; private final SupplierMapper supplierMapper;
    public PageResult<PurchaseOrderVO> list(PageQuery q) { return PageVOMapper.map(PageResult.of(mapper.selectPageWithName(new Page<>(q.getPage(), q.getPageSize()), q)), PurchaseOrderVOAssembler::from); }
    public PurchaseOrderVO get(Long id) { PurchaseOrder order=required(id); order.setSupplierName(supplierMapper.selectById(order.getSupplierId()).getSupplierName()); return PurchaseOrderVOAssembler.from(order); }
    @Transactional public PurchaseOrderVO create(PurchaseOrderRequest r) { validate(r); PurchaseOrder o=new PurchaseOrder(); apply(o,r); o.setOrderNo(OrderNumbers.next("PO")); o.setStatus("PENDING_REVIEW"); o.setCreatedBy(CurrentUser.id()); mapper.insert(o); return get(o.getId()); }
    @Transactional public PurchaseOrderVO update(Long id, PurchaseOrderRequest r) { PurchaseOrder o=required(id); if(!"PENDING_REVIEW".equals(o.getStatus())) throw new BusinessException("仅待审核订单可编辑"); validate(r); apply(o,r); mapper.updateById(o); return get(id); }
    @Transactional public void delete(Long id) { PurchaseOrder o=required(id); if(!"PENDING_REVIEW".equals(o.getStatus())&&!"CANCELLED".equals(o.getStatus())) throw new BusinessException("仅待审核或已取消订单可删除"); mapper.deleteById(id); }
    @Transactional public PurchaseOrderVO approve(Long id) { transition(id,"PENDING_REVIEW","PENDING_RECEIVE","当前状态不能审核"); return get(id); }
    @Transactional public PurchaseOrderVO receive(Long id) { int changed=mapper.update(null,new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<PurchaseOrder>().eq(PurchaseOrder::getId,id).in(PurchaseOrder::getStatus,"APPROVED","PENDING_RECEIVE").set(PurchaseOrder::getStatus,"RECEIVED"));if(changed!=1){required(id);throw new BusinessException("当前状态不能收货");}return get(id); }
    private void transition(Long id,String from,String to,String error){int changed=mapper.update(null,new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<PurchaseOrder>().eq(PurchaseOrder::getId,id).eq(PurchaseOrder::getStatus,from).set(PurchaseOrder::getStatus,to));if(changed!=1){required(id);throw new BusinessException(error);}}
    private PurchaseOrder required(Long id){PurchaseOrder value=mapper.selectById(id);if(value==null)throw new BusinessException("采购订单不存在");return value;}
    private void validate(PurchaseOrderRequest r){if(supplierMapper.selectById(r.supplierId())==null)throw new BusinessException("供应商不存在");if(r.expectedArrivalDate().isBefore(r.orderDate()))throw new BusinessException("预计到货日不能早于采购日期");}
    private void apply(PurchaseOrder o,PurchaseOrderRequest r){o.setSupplierId(r.supplierId());o.setTotalAmount(r.totalAmount());o.setOrderDate(r.orderDate());o.setExpectedArrivalDate(r.expectedArrivalDate());o.setRemark(r.remark());}
}
