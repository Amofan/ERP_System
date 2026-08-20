package com.example.erp.sales.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.erp.common.PageQuery;
import com.example.erp.sales.entity.SalesOrder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SalesOrderMapper extends BaseMapper<SalesOrder> {
    @Select("""
        <script>SELECT o.*, c.customer_name FROM sales_order o JOIN customer c ON c.id=o.customer_id
        <where>
          <if test='q.orderNo != null and q.orderNo != \"\"'>AND o.order_no LIKE CONCAT('%',#{q.orderNo},'%')</if>
          <if test='q.customerName != null and q.customerName != \"\"'>AND c.customer_name LIKE CONCAT('%',#{q.customerName},'%')</if>
          <if test='q.keyword != null and q.keyword != \"\"'>AND (o.order_no LIKE CONCAT('%',#{q.keyword},'%') OR c.customer_name LIKE CONCAT('%',#{q.keyword},'%'))</if>
          <if test='q.status != null and q.status != \"\"'>AND o.status=#{q.status}</if>
          <if test='q.startDate != null'>AND o.order_date &gt;= #{q.startDate}</if><if test='q.endDate != null'>AND o.order_date &lt;= #{q.endDate}</if>
        </where> ORDER BY o.id DESC</script>
        """)
    IPage<SalesOrder> selectPageWithName(Page<SalesOrder> page, @Param("q") PageQuery query);
}
