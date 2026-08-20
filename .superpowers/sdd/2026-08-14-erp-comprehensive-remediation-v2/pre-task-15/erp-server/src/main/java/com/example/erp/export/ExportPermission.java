package com.example.erp.export;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component("exportPermission")
public class ExportPermission {
    private static final Map<String, String> MODULE_PERMISSIONS = Map.of(
        "sales", "sales:order:list",
        "purchase", "purchase:order:list",
        "inventory", "inventory:item:list",
        "receivables", "finance:receivable:list",
        "reports", "reports:sales:view",
        "customers", "customer:list",
        "suppliers", "supplier:list",
        "users", "system:user:list"
    );

    public boolean canExport(String module, Authentication authentication) {
        String permission = MODULE_PERMISSIONS.get(module);
        return permission != null && authentication != null && authentication.getAuthorities().stream()
            .anyMatch(authority -> authority.getAuthority().equals(permission));
    }
}
