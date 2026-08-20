package com.example.erp.audit;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class AuditTargetResolverTest {
    private final AuditTargetResolver resolver = new AuditTargetResolver();

    @ParameterizedTest(name = "{0} {1} -> {2}")
    @MethodSource("routes")
    void resolvesEveryCurrentWriteRoute(String method, String path, AuditAction action, Long targetId) {
        MockHttpServletRequest request = new MockHttpServletRequest(method, path);

        AuditTargetResolver.ResolvedAudit resolved = resolver.resolve(request).orElseThrow();

        assertThat(resolved.action()).isEqualTo(action);
        assertThat(resolved.targetId()).isEqualTo(targetId);
    }

    private static Stream<Arguments> routes() {
        return Stream.of(
            route("POST", "/api/sales/orders", AuditAction.SALES_CREATE, null),
            route("PUT", "/api/sales/orders/11", AuditAction.SALES_UPDATE, 11L),
            route("DELETE", "/api/sales/orders/11", AuditAction.SALES_DELETE, 11L),
            route("POST", "/api/sales/orders/11/approve", AuditAction.SALES_APPROVE, 11L),
            route("POST", "/api/sales/orders/11/ship", AuditAction.SALES_SHIP, 11L),
            route("POST", "/api/purchase/orders", AuditAction.PURCHASE_CREATE, null),
            route("PUT", "/api/purchase/orders/12", AuditAction.PURCHASE_UPDATE, 12L),
            route("DELETE", "/api/purchase/orders/12", AuditAction.PURCHASE_DELETE, 12L),
            route("POST", "/api/purchase/orders/12/approve", AuditAction.PURCHASE_APPROVE, 12L),
            route("POST", "/api/purchase/orders/12/receive", AuditAction.PURCHASE_RECEIVE, 12L),
            route("POST", "/api/inventory/stock-in", AuditAction.INVENTORY_STOCK_IN, null),
            route("POST", "/api/inventory/stock-out", AuditAction.INVENTORY_STOCK_OUT, null),
            route("POST", "/api/inventory/items", AuditAction.INVENTORY_ITEM_CREATE, null),
            route("PUT", "/api/inventory/items/18", AuditAction.INVENTORY_ITEM_UPDATE, 18L),
            route("POST", "/api/boms", AuditAction.BOM_CREATE, null),
            route("PUT", "/api/boms/19", AuditAction.BOM_UPDATE, 19L),
            route("POST", "/api/boms/19/activate", AuditAction.BOM_ACTIVATE, 19L),
            route("POST", "/api/boms/19/archive", AuditAction.BOM_ARCHIVE, 19L),
            route("POST", "/api/production/orders", AuditAction.PRODUCTION_CREATE, null),
            route("PUT", "/api/production/orders/13", AuditAction.PRODUCTION_UPDATE, 13L),
            route("DELETE", "/api/production/orders/13", AuditAction.PRODUCTION_DELETE, 13L),
            route("POST", "/api/production/orders/13/release", AuditAction.PRODUCTION_RELEASE, 13L),
            route("POST", "/api/production/orders/13/start", AuditAction.PRODUCTION_START, 13L),
            route("POST", "/api/production/orders/13/pause", AuditAction.PRODUCTION_PAUSE, 13L),
            route("POST", "/api/production/orders/13/complete", AuditAction.PRODUCTION_COMPLETE, 13L),
            route("POST", "/api/finance/receivables/14/receive", AuditAction.FINANCE_RECEIVE, 14L),
            route("POST", "/api/customers", AuditAction.CUSTOMER_CREATE, null),
            route("PUT", "/api/customers/15", AuditAction.CUSTOMER_UPDATE, 15L),
            route("DELETE", "/api/customers/15", AuditAction.CUSTOMER_DELETE, 15L),
            route("POST", "/api/customers/15/enable", AuditAction.CUSTOMER_STATUS_CHANGE, 15L),
            route("POST", "/api/customers/15/disable", AuditAction.CUSTOMER_STATUS_CHANGE, 15L),
            route("POST", "/api/suppliers", AuditAction.SUPPLIER_CREATE, null),
            route("PUT", "/api/suppliers/16", AuditAction.SUPPLIER_UPDATE, 16L),
            route("DELETE", "/api/suppliers/16", AuditAction.SUPPLIER_DELETE, 16L),
            route("POST", "/api/suppliers/16/enable", AuditAction.SUPPLIER_STATUS_CHANGE, 16L),
            route("POST", "/api/suppliers/16/disable", AuditAction.SUPPLIER_STATUS_CHANGE, 16L),
            route("POST", "/api/system/users", AuditAction.USER_CREATE, null),
            route("PUT", "/api/system/users/17", AuditAction.USER_UPDATE, 17L),
            route("DELETE", "/api/system/users/17", AuditAction.USER_DELETE, 17L),
            route("POST", "/api/system/users/17/enable", AuditAction.USER_STATUS_CHANGE, 17L),
            route("POST", "/api/system/users/17/disable", AuditAction.USER_STATUS_CHANGE, 17L),
            route("POST", "/api/system/users/17/reset-password", AuditAction.USER_PASSWORD_RESET, 17L),
            route("POST", "/api/auth/login", AuditAction.AUTH_LOGIN, null),
            route("POST", "/api/auth/change-password", AuditAction.AUTH_CHANGE_PASSWORD, null)
        );
    }

    private static Arguments route(String method, String path, AuditAction action, Long targetId) {
        return Arguments.of(method, path, action, targetId);
    }
}
