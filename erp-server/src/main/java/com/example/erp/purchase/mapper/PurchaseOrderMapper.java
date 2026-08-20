package com.example.erp.purchase.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.erp.common.PageQuery;
import com.example.erp.purchase.entity.PurchaseOrder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface PurchaseOrderMapper extends BaseMapper<PurchaseOrder> {
    @Select("""
        <script>SELECT o.*, s.supplier_name FROM purchase_order o JOIN supplier s ON s.id=o.supplier_id
        <where>
          <if test='q.orderNo != null and q.orderNo != \"\"'>AND o.order_no LIKE CONCAT('%',#{q.orderNo},'%')</if>
          <if test='q.supplierName != null and q.supplierName != \"\"'>AND s.supplier_name LIKE CONCAT('%',#{q.supplierName},'%')</if>
          <if test='q.keyword != null and q.keyword != \"\"'>AND (o.order_no LIKE CONCAT('%',#{q.keyword},'%') OR s.supplier_name LIKE CONCAT('%',#{q.keyword},'%'))</if>
          <if test='q.status != null and q.status != \"\"'>AND o.status=#{q.status}</if>
          <if test='q.startDate != null'>AND o.order_date &gt;= #{q.startDate}</if><if test='q.endDate != null'>AND o.order_date &lt;= #{q.endDate}</if>
        </where> ORDER BY o.id DESC</script>
        """)
    IPage<PurchaseOrder> selectPageWithName(Page<PurchaseOrder> page, @Param("q") PageQuery query);
}
