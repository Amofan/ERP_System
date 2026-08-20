package com.example.erp.finance.vo;

import com.example.erp.finance.entity.Receivable;

public final class ReceivableVOAssembler {
    private ReceivableVOAssembler() {}

    public static ReceivableVO from(Receivable receivable) {
        return new ReceivableVO(
            receivable.getId(), receivable.getBillNo(), receivable.getCustomerId(), receivable.getCustomerName(),
            receivable.getReceivableAmount(), receivable.getReceivedAmount(), receivable.getOutstandingAmount(),
            receivable.getDueDate(), receivable.getStatus(), receivable.getCreatedAt(), receivable.getUpdatedAt()
        );
    }
}
