package com.example.erp.dashboard;

import com.example.erp.inventory.dto.StockOperationRequest;
import com.example.erp.inventory.service.InventoryService;
import com.example.erp.dashboard.service.impl.DashboardServiceImpl;
import com.example.erp.dashboard.vo.DashboardRange;
import com.example.erp.security.ErpUserPrincipal;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.cache.CacheManager;
import org.springframework.cache.interceptor.SimpleKey;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@WithMockUser(username = "admin")
@Import(DashboardMetricsIntegrationTest.FixedClockConfig.class)
@Sql(scripts = {"classpath:schema-test.sql", "classpath:data-test.sql"}, executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
class DashboardMetricsIntegrationTest {
    private static final ZoneId SHANGHAI = ZoneId.of("Asia/Shanghai");

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired ObjectMapper objectMapper;
    @Autowired CacheManager cacheManager;
    @Autowired InventoryService inventoryService;

    @BeforeEach
    @AfterEach
    void clearDashboardCaches() {
        List.of("dashboard-summary", "dashboard-sales-trend", "dashboard-product-ratio").forEach(name -> {
            var cache = cacheManager.getCache(name);
            if (cache != null) cache.clear();
        });
    }

    @Test
    void summaryCalculatesSalesPurchaseAndProductionMoMFromFixedNaturalMonths() throws Exception {
        clearBusinessDocuments();
        insertSales("SO-PREV", LocalDate.of(2024, 6, 30), new BigDecimal("3.00"));
        insertSales("SO-CURRENT", LocalDate.of(2024, 7, 1), new BigDecimal("4.00"));
        insertSales("SO-END-EXCLUSIVE", LocalDate.of(2024, 8, 1), new BigDecimal("1000.00"));
        insertPurchase("PO-PREV", LocalDate.of(2024, 6, 30), new BigDecimal("200.00"));
        insertPurchase("PO-CURRENT", LocalDate.of(2024, 7, 1), new BigDecimal("100.00"));
        insertProduction("MO-CURRENT", LocalDate.of(2024, 6, 1), LocalDateTime.of(2024, 7, 1, 0, 0));

        JsonNode summary = summary();

        assertThat(summary.path("salesOrderAmount").decimalValue()).isEqualByComparingTo("1007.00");
        assertThat(summary.path("purchaseOrderAmount").decimalValue()).isEqualByComparingTo("300.00");
        assertThat(summary.path("productionOrderCount").longValue()).isEqualTo(1L);
        assertThat(summary.path("salesMoM").decimalValue()).isEqualByComparingTo("33.3");
        assertThat(summary.path("purchaseMoM").decimalValue()).isEqualByComparingTo("-50.0");
        assertThat(summary.path("productionMoM").decimalValue()).isEqualByComparingTo("100.0");
        assertThat(summary.path("salesMoMAvailable").booleanValue()).isTrue();
        assertThat(summary.path("purchaseMoMAvailable").booleanValue()).isTrue();
        assertThat(summary.path("productionMoMAvailable").booleanValue()).isTrue();
        assertUnavailable(summary, "inventory");
        assertUnavailable(summary, "receivable");
        assertUnavailable(summary, "payable");
    }

    @Test
    void utcInstantBeforeShanghaiJulyUsesJuneForSummaryAndTrend() {
        clearBusinessDocuments();
        insertSales("SO-MAY", LocalDate.of(2024, 5, 1), new BigDecimal("1.00"));
        insertSales("SO-JUNE", LocalDate.of(2024, 6, 1), new BigDecimal("4.00"));
        insertSales("SO-JULY", LocalDate.of(2024, 7, 1), new BigDecimal("4.00"));

        DashboardServiceImpl beforeShanghaiJuly = dashboardServiceAt("2024-06-30T15:59:59Z");
        assertThat(beforeShanghaiJuly.summary().salesMoM()).isEqualByComparingTo("300.0");
        assertThat(beforeShanghaiJuly.salesTrend(DashboardRange.SIX_MONTHS))
            .extracting(point -> point.month())
            .containsExactly("2024-01", "2024-02", "2024-03", "2024-04", "2024-05", "2024-06");
    }

    @Test
    void utcInstantAtShanghaiJulyUsesJulyForSummaryAndTrend() {
        clearBusinessDocuments();
        insertSales("SO-MAY", LocalDate.of(2024, 5, 1), new BigDecimal("1.00"));
        insertSales("SO-JUNE", LocalDate.of(2024, 6, 1), new BigDecimal("4.00"));
        insertSales("SO-JULY", LocalDate.of(2024, 7, 1), new BigDecimal("4.00"));

        DashboardServiceImpl atShanghaiJuly = dashboardServiceAt("2024-06-30T16:00:00Z");
        assertThat(atShanghaiJuly.summary().salesMoM()).isEqualByComparingTo("0.0");
        assertThat(atShanghaiJuly.salesTrend(DashboardRange.SIX_MONTHS))
            .extracting(point -> point.month())
            .containsExactly("2024-02", "2024-03", "2024-04", "2024-05", "2024-06", "2024-07");
    }

    @Test
    void summaryUsesZeroForBothEmptyMonthsAndOneHundredWhenOnlyCurrentMonthExists() throws Exception {
        clearBusinessDocuments();
        insertPurchase("PO-CURRENT", LocalDate.of(2024, 7, 1), new BigDecimal("100.00"));

        JsonNode summary = summary();

        assertThat(summary.path("salesMoM").decimalValue()).isEqualByComparingTo("0.0");
        assertThat(summary.path("productionMoM").decimalValue()).isEqualByComparingTo("0.0");
        assertThat(summary.path("purchaseMoM").decimalValue()).isEqualByComparingTo("100.0");
        assertThat(summary.path("salesMoMAvailable").booleanValue()).isTrue();
        assertThat(summary.path("purchaseMoMAvailable").booleanValue()).isTrue();
        assertThat(summary.path("productionMoMAvailable").booleanValue()).isTrue();
    }

    @Test
    void salesTrendOnlyAcceptsEnumeratedRangesAndFillsEveryMissingMonth() throws Exception {
        clearBusinessDocuments();
        insertSales("SO-JUNE", LocalDate.of(2024, 6, 1), new BigDecimal("100.00"));
        insertSales("SO-JULY", LocalDate.of(2024, 7, 1), new BigDecimal("150.00"));

        assertContinuousTrend("6m", 6);
        assertContinuousTrend("9m", 9);
        assertContinuousTrend("12m", 12);
        mvc.perform(get("/api/dashboard/sales-trend").param("range", "7m"))
            .andExpect(status().isBadRequest());
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void transactionalInventoryWriteClearsEveryPrewarmedDashboardCacheAndRefreshesSummary() throws Exception {
        BigDecimal initialInventoryValue = summary().path("inventoryValue").decimalValue();
        BigDecimal unitCost = jdbc.queryForObject(
            "SELECT unit_cost FROM inventory_item WHERE id = 1", BigDecimal.class);
        mvc.perform(get("/api/dashboard/product-sales-ratio")).andExpect(status().isOk());
        mvc.perform(get("/api/dashboard/sales-trend").param("range", "6m")).andExpect(status().isOk());
        mvc.perform(get("/api/dashboard/sales-trend").param("range", "9m")).andExpect(status().isOk());
        mvc.perform(get("/api/dashboard/sales-trend").param("range", "12m")).andExpect(status().isOk());
        assertDashboardCachesPrewarmed();

        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
            new ErpUserPrincipal(1L, "admin", "", true, List.of()), null, List.of()));
        inventoryService.stockIn(new StockOperationRequest(1L, 2, "DASHBOARD-CACHE-TEST", "cache invalidation"));

        assertDashboardCachesCleared();
        BigDecimal expectedInventoryValue = initialInventoryValue.add(unitCost.multiply(BigDecimal.valueOf(2)));
        assertThat(summary().path("inventoryValue").decimalValue()).isEqualByComparingTo(expectedInventoryValue);
    }

    private JsonNode summary() throws Exception {
        String body = mvc.perform(get("/api/dashboard/summary"))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).path("data");
    }

    private DashboardServiceImpl dashboardServiceAt(String utcInstant) {
        return new DashboardServiceImpl(jdbc, Clock.fixed(Instant.parse(utcInstant), SHANGHAI));
    }

    private void assertContinuousTrend(String range, int expectedSize) throws Exception {
        String body = mvc.perform(get("/api/dashboard/sales-trend").param("range", range))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        JsonNode data = objectMapper.readTree(body).path("data");
        assertThat(data).hasSize(expectedSize);
        List<YearMonth> months = IntStream.range(0, expectedSize)
            .mapToObj(index -> YearMonth.of(2024, 7).minusMonths(expectedSize - 1L - index))
            .toList();
        for (int index = 0; index < expectedSize; index++) {
            assertThat(data.get(index).path("month").asText()).isEqualTo(months.get(index).toString());
        }
        assertThat(data.get(expectedSize - 2).path("value").decimalValue()).isEqualByComparingTo("100.00");
        assertThat(data.get(expectedSize - 1).path("value").decimalValue()).isEqualByComparingTo("150.00");
        assertThat(data.get(0).path("value").decimalValue()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    private void assertUnavailable(JsonNode summary, String metric) {
        assertThat(summary.path(metric + "MoM").isNull()).isTrue();
        assertThat(summary.path(metric + "MoMAvailable").booleanValue()).isFalse();
    }

    private void assertDashboardCachesPrewarmed() {
        assertThat(cacheManager.getCache("dashboard-summary").get(SimpleKey.EMPTY)).isNotNull();
        assertThat(cacheManager.getCache("dashboard-product-ratio").get(SimpleKey.EMPTY)).isNotNull();
        assertThat(cacheManager.getCache("dashboard-sales-trend").get("6m")).isNotNull();
        assertThat(cacheManager.getCache("dashboard-sales-trend").get("9m")).isNotNull();
        assertThat(cacheManager.getCache("dashboard-sales-trend").get("12m")).isNotNull();
    }

    private void assertDashboardCachesCleared() {
        assertThat(cacheManager.getCache("dashboard-summary").get(SimpleKey.EMPTY)).isNull();
        assertThat(cacheManager.getCache("dashboard-product-ratio").get(SimpleKey.EMPTY)).isNull();
        assertThat(cacheManager.getCache("dashboard-sales-trend").get("6m")).isNull();
        assertThat(cacheManager.getCache("dashboard-sales-trend").get("9m")).isNull();
        assertThat(cacheManager.getCache("dashboard-sales-trend").get("12m")).isNull();
    }

    private void clearBusinessDocuments() {
        jdbc.update("DELETE FROM sales_order_item");
        jdbc.update("DELETE FROM sales_order");
        jdbc.update("DELETE FROM purchase_order");
        jdbc.update("DELETE FROM production_order");
    }

    private void insertSales(String orderNo, LocalDate orderDate, BigDecimal amount) {
        jdbc.update("INSERT INTO sales_order(order_no,customer_id,total_amount,order_date,delivery_date,status,remark,created_by,created_at,updated_at) VALUES (?,?,?,?,?,?,?,?,?,?)",
            orderNo, 1L, amount, orderDate, orderDate.plusDays(1), "PENDING_REVIEW", "", 1L, Timestamp.valueOf(orderDate.atStartOfDay()), Timestamp.valueOf(orderDate.atStartOfDay()));
    }

    private void insertPurchase(String orderNo, LocalDate orderDate, BigDecimal amount) {
        jdbc.update("INSERT INTO purchase_order(order_no,supplier_id,total_amount,order_date,expected_arrival_date,status,remark,created_by,created_at,updated_at) VALUES (?,?,?,?,?,?,?,?,?,?)",
            orderNo, 1L, amount, orderDate, orderDate.plusDays(1), "PENDING_REVIEW", "", 1L, Timestamp.valueOf(orderDate.atStartOfDay()), Timestamp.valueOf(orderDate.atStartOfDay()));
    }

    private void insertProduction(String orderNo, LocalDate plannedStartDate, LocalDateTime createdAt) {
        jdbc.update("INSERT INTO production_order(order_no,product_name,planned_quantity,planned_start_date,planned_end_date,status,remark,created_by,created_at,updated_at) VALUES (?,?,?,?,?,?,?,?,?,?)",
            orderNo, "Dashboard test product", 1, plannedStartDate, plannedStartDate.plusDays(1), "PENDING", "", 1L, Timestamp.valueOf(createdAt), Timestamp.valueOf(createdAt));
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class FixedClockConfig {
        @Bean
        @Primary
        Clock fixedDashboardClock() {
            return Clock.fixed(Instant.parse("2024-06-30T16:30:00Z"), SHANGHAI);
        }
    }
}
