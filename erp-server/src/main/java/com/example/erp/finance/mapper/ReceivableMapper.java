package com.example.erp.finance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.erp.common.PageQuery;
import com.example.erp.finance.entity.Receivable;
import org.apache.ibatis.annotations.Mapper; import org.apache.ibatis.annotations.Param; import org.apache.ibatis.annotations.Select; import org.apache.ibatis.annotations.Update;

@Mapper
public interface ReceivableMapper extends BaseMapper<Receivable> {
    @Select("""
      <script>SELECT r.*, c.customer_name FROM receivable r JOIN customer c ON c.id=r.customer_id
      <where>
       <if test='q.billNo != null and q.billNo != \"\"'>AND r.bill_no LIKE CONCAT('%',#{q.billNo},'%')</if>
       <if test='q.customerName != null and q.customerName != \"\"'>AND c.customer_name LIKE CONCAT('%',#{q.customerName},'%')</if>
       <if test='q.keyword != null and q.keyword != \"\"'>AND (r.bill_no LIKE CONCAT('%',#{q.keyword},'%') OR c.customer_name LIKE CONCAT('%',#{q.keyword},'%'))</if>
       <if test='q.status != null and q.status != \"\"'>AND r.status=#{q.status}</if>
       <if test='q.startDate != null'>AND r.due_date &gt;= #{q.startDate}</if><if test='q.endDate != null'>AND r.due_date &lt;= #{q.endDate}</if>
      </where> ORDER BY r.id DESC</script>
      """)
    IPage<Receivable> selectPageWithName(Page<Receivable> page, @Param("q") PageQuery query);

    @Update("""
        UPDATE receivable
        SET status = CASE WHEN outstanding_amount - #{amount} = 0 THEN 'PAID' ELSE 'PARTIAL' END,
            received_amount = received_amount + #{amount},
            outstanding_amount = outstanding_amount - #{amount},
            updated_at = CURRENT_TIMESTAMP
        WHERE id = #{id} AND outstanding_amount >= #{amount}
        """)
    int receiveIfOutstanding(@Param("id") Long id, @Param("amount") java.math.BigDecimal amount);
}
