package com.example.erp.supplier.vo;

import com.example.erp.supplier.entity.Supplier;

public final class SupplierVOAssembler {
    private SupplierVOAssembler() {}

    public static SupplierVO from(Supplier supplier) {
        return new SupplierVO(
            supplier.getId(), supplier.getSupplierCode(), supplier.getSupplierName(), supplier.getSupplierType(),
            supplier.getContactName(), supplier.getPhone(), supplier.getStatus(), supplier.getAddress(),
            supplier.getRemark(), supplier.getCreatedAt(), supplier.getUpdatedAt()
        );
    }
}
