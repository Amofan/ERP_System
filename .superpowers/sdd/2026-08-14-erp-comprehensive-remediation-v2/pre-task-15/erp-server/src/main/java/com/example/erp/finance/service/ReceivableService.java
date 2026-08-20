package com.example.erp.finance.service;
import com.example.erp.common.PageQuery; import com.example.erp.common.PageResult; import com.example.erp.finance.dto.ReceivePaymentRequest; import com.example.erp.finance.vo.ReceivableStatisticsVO; import com.example.erp.finance.vo.ReceivableVO;
public interface ReceivableService { PageResult<ReceivableVO> list(PageQuery query); ReceivableVO get(Long id); ReceivableVO receive(Long id, ReceivePaymentRequest request); ReceivableStatisticsVO statistics(); }
