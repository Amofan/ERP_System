package com.example.erp.dashboard;

import com.example.erp.dashboard.vo.DashboardTrendPointVO;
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
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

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
        insertSales("SO-PREV", LocalDate.of(2024, 6, 30), new BigDecimal("100.00"));
        insertSales("SO-CURRENT", LocalDate.of(2024, 7, 1), new BigDecimal("150.00"));
        insertPurchase("PO-PREV", LocalDate.of(2024, 6, 30), new BigDecimal("200.00"));
        insertPurchase("PO-CURRENT", LocalDate.of(2024, 7, 1), new BigDecimal("100.00"));
        insertProduction("MO-CURRENT", LocalDate.of(2024, 6, 1), LocalDateTime.of(2024, 7, 1, 0, 0));

        JsonNode summary = summary();

        assertThat(summary.path("salesOrderAmount").decimalValue()).isEqualByComparingTo("250.00");
        assertThat(summary.path("purchaseOrderAmount").decimalValue()).isEqualByComparingTo("300.00");
        assertThat(summary.path("productionOrderCount").longValue()).isEqualTo(1L);
        assertThat(summary.path("salesMoM").decimalValue()).isEqualByComparingTo("50.0");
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

    private JsonNode summary() throws Exception {
        String body = mvc.perform(get("/api/dashboard/summary"))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).path("data");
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
            return Clock.fixed(Instant.parse("2024-07-15T00:00:00Z"), SHANGHAI);
        }
    }
}
