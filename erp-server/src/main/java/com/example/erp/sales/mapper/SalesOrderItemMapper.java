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
        SELECT soi.id, soi.order_id, soi.item_id,
               CASE WHEN soi.product_name_snapshot IS NULL AND soi.sku_snapshot IS NULL THEN i.sku ELSE soi.sku_snapshot END AS sku,
               CASE WHEN soi.product_name_snapshot IS NULL AND soi.sku_snapshot IS NULL THEN i.product_name ELSE soi.product_name_snapshot END AS product_name,
               CASE WHEN soi.product_name_snapshot IS NULL AND soi.sku_snapshot IS NULL THEN i.model_code ELSE soi.model_code_snapshot END AS model_code,
               CASE WHEN soi.product_name_snapshot IS NULL AND soi.sku_snapshot IS NULL THEN i.series_name ELSE soi.series_name_snapshot END AS series_name,
               CASE WHEN soi.product_name_snapshot IS NULL AND soi.sku_snapshot IS NULL THEN i.material ELSE soi.material_snapshot END AS material,
               CASE WHEN soi.product_name_snapshot IS NULL AND soi.sku_snapshot IS NULL THEN i.color ELSE soi.color_snapshot END AS color,
               CASE WHEN soi.product_name_snapshot IS NULL AND soi.sku_snapshot IS NULL THEN i.specification ELSE soi.specification_snapshot END AS specification,
               CASE WHEN soi.product_name_snapshot IS NULL AND soi.sku_snapshot IS NULL THEN i.image_url ELSE soi.image_url_snapshot END AS image_url,
               soi.quantity, soi.unit_price, soi.discount, soi.amount
        FROM sales_order_item soi
        LEFT JOIN inventory_item i ON i.id = soi.item_id
        WHERE soi.order_id = #{orderId}
        ORDER BY soi.id
        """)
    List<SalesOrderItemVO> selectByOrderId(@Param("orderId") Long orderId);
}
