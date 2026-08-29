package com.example.erp.sales.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.erp.common.BusinessException;
import com.example.erp.common.OrderNumbers;
import com.example.erp.common.PageQuery;
import com.example.erp.common.PageResult;
import com.example.erp.common.CurrentUser;
import com.example.erp.common.vo.PageVOMapper;
import com.example.erp.customer.mapper.CustomerMapper;
import com.example.erp.sales.dto.SalesOrderRequest;
import com.example.erp.sales.entity.SalesOrder;
import com.example.erp.sales.mapper.SalesOrderMapper;
import com.example.erp.sales.mapper.SalesOrderItemMapper;
import com.example.erp.sales.entity.SalesOrderItem;
import com.example.erp.sales.service.SalesOrderService;
import com.example.erp.inventory.mapper.InventoryItemMapper;
import com.example.erp.sales.vo.SalesOrderVO;
import com.example.erp.sales.vo.SalesOrderVOAssembler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service @RequiredArgsConstructor
public class SalesOrderServiceImpl implements SalesOrderService {
    private final SalesOrderMapper mapper; private final SalesOrderItemMapper itemMapper; private final CustomerMapper customerMapper; private final InventoryItemMapper inventoryItemMapper;
    public PageResult<SalesOrderVO> list(PageQuery query) { return PageVOMapper.map(PageResult.of(mapper.selectPageWithName(new Page<>(query.getPage(), query.getPageSize()), query)), SalesOrderVOAssembler::from); }
    public SalesOrderVO get(Long id) { SalesOrder order = required(id); order.setCustomerName(customerMapper.selectById(order.getCustomerId()).getCustomerName()); return SalesOrderVOAssembler.from(order, itemMapper.selectByOrderId(id)); }
    @Transactional public SalesOrderVO create(SalesOrderRequest request) { Map<Long, com.example.erp.inventory.entity.InventoryItem> catalog = validate(request); SalesOrder order = new SalesOrder(); apply(order, request); order.setOrderNo(OrderNumbers.next("SO")); order.setStatus("PENDING_REVIEW"); order.setCreatedBy(CurrentUser.id()); mapper.insert(order); saveItems(order.getId(),request,catalog); return get(order.getId()); }
    @Transactional public SalesOrderVO update(Long id, SalesOrderRequest request) { SalesOrder order = required(id); if (!"PENDING_REVIEW".equals(order.getStatus())) throw new BusinessException("仅待审核订单可编辑"); Map<Long, com.example.erp.inventory.entity.InventoryItem> catalog = validate(request); apply(order, request); mapper.updateById(order); itemMapper.delete(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SalesOrderItem>().eq(SalesOrderItem::getOrderId,id)); saveItems(id,request,catalog); return get(id); }
    @Transactional public void delete(Long id) { SalesOrder order = required(id); if (!"PENDING_REVIEW".equals(order.getStatus()) && !"CANCELLED".equals(order.getStatus())) throw new BusinessException("仅待审核或已取消订单可删除"); mapper.deleteById(id); }
    @Transactional public SalesOrderVO approve(Long id) { transition(id, "PENDING_REVIEW", "PENDING_SHIP", "当前状态不能审核"); return get(id); }
    @Transactional public SalesOrderVO ship(Long id) { int changed=mapper.update(null,new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<SalesOrder>().eq(SalesOrder::getId,id).in(SalesOrder::getStatus,"APPROVED","PENDING_SHIP").set(SalesOrder::getStatus,"SHIPPED"));if(changed!=1){required(id);throw new BusinessException("当前状态不能发货");}return get(id); }
    private void transition(Long id, String from, String to, String error) { int changed = mapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<SalesOrder>().eq(SalesOrder::getId,id).eq(SalesOrder::getStatus,from).set(SalesOrder::getStatus,to)); if (changed != 1) { required(id); throw new BusinessException(error); } }
    private SalesOrder required(Long id) { SalesOrder value = mapper.selectById(id); if (value == null) throw new BusinessException("销售订单不存在"); return value; }
    private Map<Long, com.example.erp.inventory.entity.InventoryItem> validate(SalesOrderRequest request) { if (customerMapper.selectById(request.customerId()) == null) throw new BusinessException("客户不存在"); var itemIds=request.items().stream().map(SalesOrderRequest.Item::itemId).distinct().toList();var inventoryItems=inventoryItemMapper.selectByIds(itemIds);if(inventoryItems.size()!=itemIds.size())throw new BusinessException("商品不存在");if(inventoryItems.stream().anyMatch(item->!"FINISHED_GOOD".equals(item.getItemType())||"DISABLED".equals(item.getStatus())))throw new BusinessException("销售订单只能选择启用的成品"); if (request.deliveryDate().isBefore(request.orderDate())) throw new BusinessException("交货日期不能早于订单日期"); return inventoryItems.stream().collect(Collectors.toMap(com.example.erp.inventory.entity.InventoryItem::getId, Function.identity())); }
    private void apply(SalesOrder order, SalesOrderRequest request) { order.setCustomerId(request.customerId()); order.setTotalAmount(total(request)); order.setOrderDate(request.orderDate()); order.setDeliveryDate(request.deliveryDate()); order.setRemark(request.remark()); }
    private BigDecimal total(SalesOrderRequest request){return request.items().stream().map(item->item.unitPrice().multiply(BigDecimal.valueOf(item.quantity())).multiply(item.discount()).divide(BigDecimal.valueOf(100),2,RoundingMode.HALF_UP)).reduce(BigDecimal.ZERO,BigDecimal::add);}
    private void saveItems(Long orderId,SalesOrderRequest request,Map<Long, com.example.erp.inventory.entity.InventoryItem> catalog){for(var input:request.items()){var source=catalog.get(input.itemId());SalesOrderItem item=new SalesOrderItem();item.setOrderId(orderId);item.setItemId(input.itemId());item.setProductNameSnapshot(source.getProductName());item.setSkuSnapshot(source.getSku());item.setModelCodeSnapshot(source.getModelCode());item.setSeriesNameSnapshot(source.getSeriesName());item.setMaterialSnapshot(source.getMaterial());item.setColorSnapshot(source.getColor());item.setSpecificationSnapshot(source.getSpecification());item.setImageUrlSnapshot(source.getImageUrl());item.setQuantity(input.quantity());item.setUnitPrice(input.unitPrice());item.setDiscount(input.discount());item.setAmount(input.unitPrice().multiply(BigDecimal.valueOf(input.quantity())).multiply(input.discount()).divide(BigDecimal.valueOf(100),2,RoundingMode.HALF_UP));itemMapper.insert(item);}}
}
