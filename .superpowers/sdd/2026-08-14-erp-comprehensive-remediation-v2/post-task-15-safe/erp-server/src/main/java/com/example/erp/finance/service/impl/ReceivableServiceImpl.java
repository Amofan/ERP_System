package com.example.erp.finance.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page; import com.example.erp.common.BusinessException; import com.example.erp.common.PageQuery; import com.example.erp.common.PageResult; import com.example.erp.common.vo.PageVOMapper; import com.example.erp.customer.mapper.CustomerMapper; import com.example.erp.finance.dto.ReceivePaymentRequest; import com.example.erp.finance.entity.Receivable; import com.example.erp.finance.mapper.ReceivableMapper; import com.example.erp.finance.service.ReceivableService; import com.example.erp.finance.vo.ReceivableStatisticsVO; import com.example.erp.finance.vo.ReceivableVO; import com.example.erp.finance.vo.ReceivableVOAssembler; import lombok.RequiredArgsConstructor; import org.springframework.jdbc.core.JdbcTemplate; import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional; import java.math.BigDecimal; import java.time.LocalDate;

@Service @RequiredArgsConstructor
public class ReceivableServiceImpl implements ReceivableService {
    private final ReceivableMapper mapper; private final CustomerMapper customerMapper; private final JdbcTemplate jdbc;
    public PageResult<ReceivableVO> list(PageQuery q){refreshOverdue();return PageVOMapper.map(PageResult.of(mapper.selectPageWithName(new Page<>(q.getPage(),q.getPageSize()),q)),ReceivableVOAssembler::from);}
    public ReceivableVO get(Long id){Receivable r=required(id);refresh(r);return toVO(r);}
    @Transactional public ReceivableVO receive(Long id,ReceivePaymentRequest request){if(mapper.receiveIfOutstanding(id,request.amount())!=1){required(id);throw new BusinessException("收款金额不能超过未收金额");}return toVO(required(id));}
    public ReceivableStatisticsVO statistics(){refreshOverdue();return new ReceivableStatisticsVO(sum("receivable_amount",null),jdbc.queryForObject("SELECT COALESCE(SUM(receivable_amount),0) FROM receivable WHERE created_at >= ?",BigDecimal.class,LocalDate.now().withDayOfMonth(1).atStartOfDay()),sum("received_amount",null),sum("outstanding_amount","OVERDUE"));}
    private BigDecimal sum(String column,String status){String sql="SELECT COALESCE(SUM("+column+"),0) FROM receivable"+(status==null?"":" WHERE status=?");return status==null?jdbc.queryForObject(sql,BigDecimal.class):jdbc.queryForObject(sql,BigDecimal.class,status);}
    private void refreshOverdue(){jdbc.update("UPDATE receivable SET status='OVERDUE' WHERE due_date < CURRENT_DATE AND outstanding_amount > 0 AND status IN ('UNPAID','PARTIAL')");}
    private void refresh(Receivable r){if(r.getDueDate()!=null&&r.getDueDate().isBefore(LocalDate.now())&&r.getOutstandingAmount().signum()>0&&!"OVERDUE".equals(r.getStatus())){r.setStatus("OVERDUE");mapper.updateById(r);}}
    private ReceivableVO toVO(Receivable receivable){receivable.setCustomerName(customerMapper.selectById(receivable.getCustomerId()).getCustomerName());return ReceivableVOAssembler.from(receivable);}
    private Receivable required(Long id){Receivable r=mapper.selectById(id);if(r==null)throw new BusinessException("应收账款不存在");return r;}
}
