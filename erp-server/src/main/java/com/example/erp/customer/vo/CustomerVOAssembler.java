package com.example.erp.customer.vo;

import com.example.erp.customer.entity.Customer;

public final class CustomerVOAssembler {
    private CustomerVOAssembler() {}

    public static CustomerVO from(Customer customer) {
        return new CustomerVO(
            customer.getId(), customer.getCustomerCode(), customer.getCustomerName(), customer.getCustomerType(),
            customer.getContactName(), customer.getPhone(), customer.getStatus(), customer.getAddress(),
            customer.getRemark(), customer.getCreatedAt(), customer.getUpdatedAt()
        );
    }
}
