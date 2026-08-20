package com.example.erp.dashboard;

import lombok.RequiredArgsConstructor;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;

@Aspect
@Component
@RequiredArgsConstructor
public class DashboardCacheInvalidationAspect {
    private static final List<String> DASHBOARD_CACHES = List.of(
        "dashboard-summary", "dashboard-sales-trend", "dashboard-product-ratio"
    );
    private final CacheManager cacheManager;

    @AfterReturning("execution(* com.example.erp..service..*(..)) && @annotation(org.springframework.transaction.annotation.Transactional)")
    public void clearAfterTransactionalWrite() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() { clearCaches(); }
            });
            return;
        }
        clearCaches();
    }

    private void clearCaches() {
        // Clearing the whole trend cache removes every strict DashboardRange key after a write.
        DASHBOARD_CACHES.forEach(name -> {
            var cache = cacheManager.getCache(name);
            if (cache != null) cache.clear();
        });
    }
}
