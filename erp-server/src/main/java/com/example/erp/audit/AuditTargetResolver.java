package com.example.erp.audit;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpMethod;
import org.springframework.http.server.PathContainer;
import org.springframework.stereotype.Component;
import org.springframework.web.util.pattern.PathPattern;
import org.springframework.web.util.pattern.PathPatternParser;

import java.util.List;
import java.util.Optional;

import static com.example.erp.audit.AuditAction.*;

@Component
public class AuditTargetResolver {
    private static final PathPatternParser PARSER = new PathPatternParser();
    private static final List<Route> ROUTES = List.of(
        route(HttpMethod.POST, "/api/sales/orders", SALES_CREATE),
        route(HttpMethod.PUT, "/api/sales/orders/{id}", SALES_UPDATE),
        route(HttpMethod.DELETE, "/api/sales/orders/{id}", SALES_DELETE),
        route(HttpMethod.POST, "/api/sales/orders/{id}/approve", SALES_APPROVE),
        route(HttpMethod.POST, "/api/sales/orders/{id}/ship", SALES_SHIP),
        route(HttpMethod.POST, "/api/purchase/orders", PURCHASE_CREATE),
        route(HttpMethod.PUT, "/api/purchase/orders/{id}", PURCHASE_UPDATE),
        route(HttpMethod.DELETE, "/api/purchase/orders/{id}", PURCHASE_DELETE),
        route(HttpMethod.POST, "/api/purchase/orders/{id}/approve", PURCHASE_APPROVE),
        route(HttpMethod.POST, "/api/purchase/orders/{id}/receive", PURCHASE_RECEIVE),
        route(HttpMethod.POST, "/api/inventory/stock-in", INVENTORY_STOCK_IN),
        route(HttpMethod.POST, "/api/inventory/stock-out", INVENTORY_STOCK_OUT),
        route(HttpMethod.POST, "/api/inventory/items", INVENTORY_ITEM_CREATE),
        route(HttpMethod.PUT, "/api/inventory/items/{id}", INVENTORY_ITEM_UPDATE),
        route(HttpMethod.POST, "/api/boms", BOM_CREATE),
        route(HttpMethod.PUT, "/api/boms/{id}", BOM_UPDATE),
        route(HttpMethod.POST, "/api/boms/{id}/activate", BOM_ACTIVATE),
        route(HttpMethod.POST, "/api/boms/{id}/archive", BOM_ARCHIVE),
        route(HttpMethod.POST, "/api/production/orders", PRODUCTION_CREATE),
        route(HttpMethod.PUT, "/api/production/orders/{id}", PRODUCTION_UPDATE),
        route(HttpMethod.DELETE, "/api/production/orders/{id}", PRODUCTION_DELETE),
        route(HttpMethod.POST, "/api/production/orders/{id}/release", PRODUCTION_RELEASE),
        route(HttpMethod.POST, "/api/production/orders/{id}/start", PRODUCTION_START),
        route(HttpMethod.POST, "/api/production/orders/{id}/pause", PRODUCTION_PAUSE),
        route(HttpMethod.POST, "/api/production/orders/{id}/complete", PRODUCTION_COMPLETE),
        route(HttpMethod.POST, "/api/finance/receivables/{id}/receive", FINANCE_RECEIVE),
        route(HttpMethod.POST, "/api/customers", CUSTOMER_CREATE),
        route(HttpMethod.PUT, "/api/customers/{id}", CUSTOMER_UPDATE),
        route(HttpMethod.DELETE, "/api/customers/{id}", CUSTOMER_DELETE),
        route(HttpMethod.POST, "/api/customers/{id}/enable", CUSTOMER_STATUS_CHANGE),
        route(HttpMethod.POST, "/api/customers/{id}/disable", CUSTOMER_STATUS_CHANGE),
        route(HttpMethod.POST, "/api/suppliers", SUPPLIER_CREATE),
        route(HttpMethod.PUT, "/api/suppliers/{id}", SUPPLIER_UPDATE),
        route(HttpMethod.DELETE, "/api/suppliers/{id}", SUPPLIER_DELETE),
        route(HttpMethod.POST, "/api/suppliers/{id}/enable", SUPPLIER_STATUS_CHANGE),
        route(HttpMethod.POST, "/api/suppliers/{id}/disable", SUPPLIER_STATUS_CHANGE),
        route(HttpMethod.POST, "/api/system/users", USER_CREATE),
        route(HttpMethod.PUT, "/api/system/users/{id}", USER_UPDATE),
        route(HttpMethod.DELETE, "/api/system/users/{id}", USER_DELETE),
        route(HttpMethod.POST, "/api/system/users/{id}/enable", USER_STATUS_CHANGE),
        route(HttpMethod.POST, "/api/system/users/{id}/disable", USER_STATUS_CHANGE),
        route(HttpMethod.POST, "/api/system/users/{id}/reset-password", USER_PASSWORD_RESET),
        route(HttpMethod.POST, "/api/auth/login", AUTH_LOGIN),
        route(HttpMethod.POST, "/api/auth/change-password", AUTH_CHANGE_PASSWORD)
    );

    public Optional<ResolvedAudit> resolve(HttpServletRequest request) {
        HttpMethod method = HttpMethod.valueOf(request.getMethod());
        PathContainer path = PathContainer.parsePath(request.getRequestURI());
        for (Route route : ROUTES) {
            if (route.method() != method) continue;
            PathPattern.PathMatchInfo match = route.pattern().matchAndExtract(path);
            if (match == null) continue;
            return Optional.of(new ResolvedAudit(route.action(), parseId(match)));
        }
        return Optional.empty();
    }

    private static Long parseId(PathPattern.PathMatchInfo match) {
        String value = match.getUriVariables().get("id");
        if (value == null) return null;
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static Route route(HttpMethod method, String path, AuditAction action) {
        return new Route(method, PARSER.parse(path), action);
    }

    public record ResolvedAudit(AuditAction action, Long targetId) {}

    private record Route(HttpMethod method, PathPattern pattern, AuditAction action) {}
}
