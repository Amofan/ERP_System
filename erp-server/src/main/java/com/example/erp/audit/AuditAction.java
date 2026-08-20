package com.example.erp.audit;

public enum AuditAction {
    SALES_CREATE("sales.create"),
    SALES_UPDATE("sales.update"),
    SALES_DELETE("sales.delete"),
    SALES_APPROVE("sales.approve"),
    SALES_SHIP("sales.ship"),
    PURCHASE_CREATE("purchase.create"),
    PURCHASE_UPDATE("purchase.update"),
    PURCHASE_DELETE("purchase.delete"),
    PURCHASE_APPROVE("purchase.approve"),
    PURCHASE_RECEIVE("purchase.receive"),
    INVENTORY_STOCK_IN("inventory.stock_in"),
    INVENTORY_STOCK_OUT("inventory.stock_out"),
    INVENTORY_ITEM_CREATE("inventory.item_create"),
    INVENTORY_ITEM_UPDATE("inventory.item_update"),
    BOM_CREATE("bom.create"),
    BOM_UPDATE("bom.update"),
    BOM_ACTIVATE("bom.activate"),
    BOM_ARCHIVE("bom.archive"),
    PRODUCTION_CREATE("production.create"),
    PRODUCTION_UPDATE("production.update"),
    PRODUCTION_DELETE("production.delete"),
    PRODUCTION_RELEASE("production.release"),
    PRODUCTION_START("production.start"),
    PRODUCTION_PAUSE("production.pause"),
    PRODUCTION_COMPLETE("production.complete"),
    FINANCE_RECEIVE("finance.receive"),
    CUSTOMER_CREATE("customer.create"),
    CUSTOMER_UPDATE("customer.update"),
    CUSTOMER_DELETE("customer.delete"),
    CUSTOMER_STATUS_CHANGE("customer.status_change"),
    SUPPLIER_CREATE("supplier.create"),
    SUPPLIER_UPDATE("supplier.update"),
    SUPPLIER_DELETE("supplier.delete"),
    SUPPLIER_STATUS_CHANGE("supplier.status_change"),
    USER_CREATE("user.create"),
    USER_UPDATE("user.update"),
    USER_DELETE("user.delete"),
    USER_STATUS_CHANGE("user.status_change"),
    USER_ROLE_CHANGE("user.role_change"),
    USER_PASSWORD_RESET("user.password_reset"),
    AUTH_LOGIN("auth.login"),
    AUTH_CHANGE_PASSWORD("auth.change_password");

    private final String code;

    AuditAction(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }

    public String module() {
        return code.substring(0, code.indexOf('.'));
    }
}
