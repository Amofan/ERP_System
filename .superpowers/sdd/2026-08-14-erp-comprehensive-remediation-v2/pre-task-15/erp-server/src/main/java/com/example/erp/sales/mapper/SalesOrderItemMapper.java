package com.example.erp.sales.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.erp.sales.entity.SalesOrderItem;
import com.example.erp.sales.vo.SalesOrderItemVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import java.util.List;

@Mapper
public interface SalesOrderItemMapper extends BaseMapper<SalesOrderItem> {
    @Select("""
        SELECT soi.id, soi.order_id, soi.item_id, i.sku, i.product_name,
               soi.quantity, soi.unit_price, soi.discount, soi.amount
        FROM sales_order_item soi
        JOIN inventory_item i ON i.id = soi.item_id
        WHERE soi.order_id = #{orderId}
        ORDER BY soi.id
        """)
    List<SalesOrderItemVO> selectByOrderId(@Param("orderId") Long orderId);
}
