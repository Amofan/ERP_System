package com.example.erp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.cache.CacheManager;
import java.io.ByteArrayInputStream;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = {"classpath:schema-test.sql", "classpath:data-test.sql"}, executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
class ErpApiIntegrationTest {
    private static final ZoneId SHANGHAI = ZoneId.of("Asia/Shanghai");

    @Autowired MockMvc mvc; @Autowired ObjectMapper objectMapper; @Autowired JdbcTemplate jdbc; @Autowired CacheManager cacheManager; @Autowired Clock clock;

    @BeforeEach void clearCaches() {
        cacheManager.getCacheNames().forEach(name -> {
            var cache = cacheManager.getCache(name);
            if (cache != null) cache.clear();
        });
    }

    @Test void loginReturnsJwtAndPermissions() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"username\":\"admin\",\"password\":\"123456\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200)).andExpect(jsonPath("$.data.token").isNotEmpty()).andExpect(jsonPath("$.data.user.roles[0]").value("SUPER_ADMIN"));
    }

    @Test void browserOriginCanLoginThroughCorsConfiguration() throws Exception {
        mvc.perform(post("/api/auth/login")
                .header("Origin", "http://127.0.0.1:5174")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"admin\",\"password\":\"123456\"}"))
            .andExpect(status().isOk())
            .andExpect(header().string("Access-Control-Allow-Origin", "http://127.0.0.1:5174"))
            .andExpect(jsonPath("$.data.token").isNotEmpty());
    }

    @Test void protectedApiRejectsAnonymousRequests() throws Exception { mvc.perform(get("/api/sales/orders")).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(401)); }

    @Test void salesWorkflowIsStatefulAndRejectsDuplicateApproval() throws Exception {
        String token=token();
        mvc.perform(post("/api/sales/orders/1/approve").header("Authorization","Bearer "+token)).andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("PENDING_SHIP"));
        mvc.perform(post("/api/sales/orders/1/approve").header("Authorization","Bearer "+token)).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("当前状态不能审核"));
    }

    @Test void approvedOrdersCanContinueToShippingAndReceiving() throws Exception {
        String authorization = "Bearer " + token();
        jdbc.update("UPDATE sales_order SET status='APPROVED' WHERE id=2");
        mvc.perform(post("/api/sales/orders/2/ship").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("SHIPPED"));

        jdbc.update("UPDATE purchase_order SET status='APPROVED' WHERE id=1");
        mvc.perform(post("/api/purchase/orders/1/receive").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("RECEIVED"));
    }

    @Test void stockOutIsTransactionalAndChecksAvailableQuantity() throws Exception {
        String token=token();
        mvc.perform(post("/api/inventory/stock-out").header("Authorization","Bearer "+token).contentType(MediaType.APPLICATION_JSON).content("{\"itemId\":1,\"quantity\":100}"))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("出库数量不能超过可用库存"));
        mvc.perform(get("/api/inventory/items/1").header("Authorization","Bearer "+token)).andExpect(jsonPath("$.data.availableQuantity").value(40));
    }

    @Test void concurrentStockOutNeverOversellsOrCreatesExtraTransactions() throws Exception {
        String authorization = "Bearer " + token();
        List<Integer> statuses = runConcurrently(8, () -> mvc.perform(post("/api/inventory/stock-out")
                .header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"itemId\":1,\"quantity\":10}"))
            .andReturn().getResponse().getStatus());

        assertThat(statuses).filteredOn(status -> status == 200).hasSize(4);
        assertThat(statuses).filteredOn(status -> status == 400).hasSize(4);
        assertThat(jdbc.queryForObject("SELECT available_quantity FROM inventory_item WHERE id=1", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM inventory_transaction WHERE sku='FG-CABINET-001' AND type='OUT'", Integer.class)).isEqualTo(4);
    }

    @Test void inventoryAlertsIncludeOutOfStockItems() throws Exception {
        String authorization = "Bearer " + token();
        mvc.perform(post("/api/inventory/stock-out").header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON).content("{\"itemId\":1,\"quantity\":40}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("OUT_OF_STOCK"));
        mvc.perform(get("/api/inventory/alerts").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.total").value(1))
            .andExpect(jsonPath("$.data.records[0].status").value("OUT_OF_STOCK"));
    }

    @Test void purchaseProductionAndReceivableWorkflowsReachTheirExpectedStates() throws Exception {
        String authorization = "Bearer " + token();
        mvc.perform(post("/api/purchase/orders/1/approve").header("Authorization", authorization))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("PENDING_RECEIVE"));
        mvc.perform(post("/api/purchase/orders/1/receive").header("Authorization", authorization))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("RECEIVED"));

        mvc.perform(post("/api/production/orders/1/release").header("Authorization", authorization))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("RELEASED"));
        mvc.perform(post("/api/production/orders/1/start").header("Authorization", authorization))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("IN_PROGRESS"));
        mvc.perform(post("/api/production/orders/1/pause").header("Authorization", authorization))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("PAUSED"));
        mvc.perform(post("/api/production/orders/1/start").header("Authorization", authorization))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("IN_PROGRESS"));
        mvc.perform(post("/api/production/orders/1/complete").header("Authorization", authorization))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("COMPLETED"));

        mvc.perform(post("/api/finance/receivables/1/receive").header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":456}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("PARTIAL"))
            .andExpect(jsonPath("$.data.outstandingAmount").value(23000));
        mvc.perform(post("/api/finance/receivables/1/receive").header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":23001}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("收款金额不能超过未收金额"));
    }

    @Test void concurrentReceiptsNeverExceedTheOutstandingBalance() throws Exception {
        String authorization = "Bearer " + token();
        List<Integer> statuses = runConcurrently(8, () -> mvc.perform(post("/api/finance/receivables/1/receive")
                .header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"amount\":5000}"))
            .andReturn().getResponse().getStatus());

        assertThat(statuses).filteredOn(status -> status == 200).hasSize(4);
        assertThat(statuses).filteredOn(status -> status == 400).hasSize(4);
        assertThat(jdbc.queryForObject("SELECT received_amount FROM receivable WHERE id=1", java.math.BigDecimal.class)).isEqualByComparingTo("20000");
        assertThat(jdbc.queryForObject("SELECT outstanding_amount FROM receivable WHERE id=1", java.math.BigDecimal.class)).isEqualByComparingTo("3456");
    }

    @Test void customerSupplierAndUserCrudPersistAndRespectSafetyRules() throws Exception {
        String authorization = "Bearer " + token();
        MvcResult customer = mvc.perform(post("/api/customers").header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"customerName\":\"验收客户\",\"customerType\":\"科技企业\",\"contactName\":\"陈工\",\"phone\":\"13900000000\",\"status\":\"ACTIVE\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.customerCode").isNotEmpty()).andReturn();
        long customerId = objectMapper.readTree(customer.getResponse().getContentAsString()).path("data").path("id").asLong();
        mvc.perform(post("/api/customers/{id}/disable", customerId).header("Authorization", authorization))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("DISABLED"));
        mvc.perform(delete("/api/customers/{id}", customerId).header("Authorization", authorization)).andExpect(status().isOk());

        MvcResult supplier = mvc.perform(post("/api/suppliers").header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"supplierName\":\"验收供应商\",\"supplierType\":\"设备供应商\",\"contactName\":\"林工\",\"phone\":\"13700000000\",\"status\":\"ACTIVE\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.supplierCode").isNotEmpty()).andReturn();
        long supplierId = objectMapper.readTree(supplier.getResponse().getContentAsString()).path("data").path("id").asLong();
        mvc.perform(post("/api/suppliers/{id}/disable", supplierId).header("Authorization", authorization))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("DISABLED"));
        mvc.perform(delete("/api/suppliers/{id}", supplierId).header("Authorization", authorization)).andExpect(status().isOk());

        MvcResult user = mvc.perform(post("/api/system/users").header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"acceptance_user\",\"realName\":\"验收用户\",\"phone\":\"13600000000\",\"departmentId\":1,\"roleId\":1,\"status\":\"ACTIVE\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.passwordHash").doesNotExist()).andReturn();
        long userId = objectMapper.readTree(user.getResponse().getContentAsString()).path("data").path("id").asLong();
        mvc.perform(post("/api/system/users/{id}/reset-password", userId).header("Authorization", authorization)).andExpect(status().isOk());
        mvc.perform(post("/api/system/users/{id}/disable", userId).header("Authorization", authorization))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("DISABLED"));
        mvc.perform(delete("/api/system/users/{id}", userId).header("Authorization", authorization)).andExpect(status().isOk());
        mvc.perform(delete("/api/system/users/1").header("Authorization", authorization))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("不能删除默认管理员"));
    }

    @Test void pagedSalesQueryIncludesCustomerName() throws Exception {
        mvc.perform(get("/api/sales/orders?page=1&pageSize=10&customerName=北京").header("Authorization","Bearer "+token()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(1)).andExpect(jsonPath("$.data.records[0].customerName").value("北京科技有限公司"));
    }

    @Test void dashboardAndExportReturnRealData() throws Exception {
        String token=token();
        YearMonth currentMonth = YearMonth.now(clock.withZone(SHANGHAI));
        mvc.perform(get("/api/dashboard/summary").header("Authorization","Bearer "+token)).andExpect(status().isOk()).andExpect(jsonPath("$.data.salesOrderAmount").value(69134));
        mvc.perform(get("/api/dashboard/sales-trend?range=9m").header("Authorization","Bearer "+token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.length()").value(9))
            .andExpect(jsonPath("$.data[0].month").value(currentMonth.minusMonths(8).toString()))
            .andExpect(jsonPath("$.data[8].month").value(currentMonth.toString()));
        mvc.perform(get("/api/dashboard/product-sales-ratio").header("Authorization","Bearer "+token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].name").value("流体设备"))
            .andExpect(jsonPath("$.data[0].value").value(36000));
        MvcResult result=mvc.perform(get("/api/export/sales").header("Authorization","Bearer "+token)).andExpect(status().isOk()).andExpect(header().string("Content-Type","application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")).andReturn();
        assertThat(result.getResponse().getContentAsByteArray().length).isGreaterThan(1000);
    }

    @Test void dashboardCacheIsEvictedAfterBusinessWrites() throws Exception {
        String authorization = "Bearer " + token();
        mvc.perform(get("/api/dashboard/summary").header("Authorization", authorization))
            .andExpect(jsonPath("$.data.salesOrderAmount").value(69134));
        String payload = """
            {"customerId":1,"orderDate":"2024-07-01","deliveryDate":"2024-07-10","items":[
              {"itemId":1,"quantity":1,"unitPrice":100,"discount":100}
            ]}
            """;
        mvc.perform(post("/api/sales/orders").header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON).content(payload))
            .andExpect(status().isOk());
        mvc.perform(get("/api/dashboard/summary").header("Authorization", authorization))
            .andExpect(jsonPath("$.data.salesOrderAmount").value(69234));
    }

    @Test void dashboardSalesTrendHonorsRequestedMonthCount() throws Exception {
        YearMonth currentMonth = YearMonth.now(clock.withZone(SHANGHAI));
        mvc.perform(get("/api/dashboard/sales-trend").param("range", "6m").header("Authorization", "Bearer " + token()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.length()").value(6))
            .andExpect(jsonPath("$.data[0].month").value(currentMonth.minusMonths(5).toString()))
            .andExpect(jsonPath("$.data[5].month").value(currentMonth.toString()));
    }

    @Test void salesExportUsesTheCurrentFilters() throws Exception {
        MvcResult result = mvc.perform(get("/api/export/sales")
                .param("customerName", "北京")
                .header("Authorization", "Bearer " + token()))
            .andExpect(status().isOk()).andReturn();
        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(result.getResponse().getContentAsByteArray()))) {
            var sheet = workbook.getSheetAt(0);
            assertThat(sheet.getLastRowNum()).isEqualTo(1);
            assertThat(sheet.getRow(1).getCell(1).getStringCellValue()).isEqualTo("北京科技有限公司");
        }
    }

    @Test void salesCreationRejectsUnknownItemsBeforePersistingTheOrder() throws Exception {
        String payload = """
            {"customerId":1,"orderDate":"2024-07-01","deliveryDate":"2024-07-10","items":[
              {"itemId":999,"quantity":1,"unitPrice":100,"discount":100}
            ]}
            """;
        mvc.perform(post("/api/sales/orders").header("Authorization", "Bearer " + token())
                .contentType(MediaType.APPLICATION_JSON).content(payload))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("商品不存在"));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM sales_order", Integer.class)).isEqualTo(2);
    }

    @Test void salesCreationOnlyAcceptsEnabledFinishedProducts() throws Exception {
        String materialPayload = """
            {"customerId":1,"orderDate":"2024-07-01","deliveryDate":"2024-07-10","items":[
              {"itemId":4,"quantity":1,"unitPrice":100,"discount":100}
            ]}
            """;
        String disabledProductPayload = """
            {"customerId":1,"orderDate":"2024-07-01","deliveryDate":"2024-07-10","items":[
              {"itemId":2,"quantity":1,"unitPrice":100,"discount":100}
            ]}
            """;
        String authorization = "Bearer " + token();

        mvc.perform(post("/api/sales/orders").header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON).content(materialPayload))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("销售订单只能选择启用的成品"));

        jdbc.update("UPDATE inventory_item SET status='DISABLED' WHERE id=2");
        mvc.perform(post("/api/sales/orders").header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON).content(disabledProductPayload))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("销售订单只能选择启用的成品"));

        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM sales_order", Integer.class)).isEqualTo(2);
    }

    @Test void referencedCustomersAndSuppliersReturnConflictInsteadOfServerError() throws Exception {
        String authorization = "Bearer " + token();
        mvc.perform(delete("/api/customers/1").header("Authorization", authorization))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.message").value("客户已被业务单据引用，不能删除"));
        mvc.perform(delete("/api/suppliers/1").header("Authorization", authorization))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.message").value("供应商已被业务单据引用，不能删除"));
    }

    @Test void duplicateCustomerAndSupplierCodesReturnConflictInsteadOfServerError() throws Exception {
        String authorization = "Bearer " + token();
        mvc.perform(post("/api/customers").header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"customerCode":"C0001","customerName":"重复客户","customerType":"科技企业",
                     "contactName":"测试联系人","phone":"13800009999","status":"ACTIVE"}
                    """))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.message").value("数据冲突，请检查唯一字段或关联数据"));

        mvc.perform(post("/api/suppliers").header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"supplierCode":"S0001","supplierName":"重复供应商","supplierType":"原材料供应商",
                     "contactName":"测试联系人","phone":"13600009999","status":"ACTIVE"}
                    """))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.message").value("数据冲突，请检查唯一字段或关联数据"));
    }

    @Test void testProfileHealthDoesNotDependOnExternalRedis() throws Exception {
        mvc.perform(get("/actuator/health"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test void reportExportAppliesTheSameFiltersAsTheReportPage() throws Exception {
        MvcResult result = mvc.perform(get("/api/export/reports")
                .param("customer", "北京")
                .param("category", "电气设备")
                .param("salesperson", "张管理员")
                .param("startDate", "2024-06-01")
                .param("endDate", "2024-06-01")
                .header("Authorization", "Bearer " + token()))
            .andExpect(status().isOk())
            .andReturn();

        try (XSSFWorkbook workbook = new XSSFWorkbook(
                new ByteArrayInputStream(result.getResponse().getContentAsByteArray()))) {
            var sheet = workbook.getSheetAt(0);
            assertThat(sheet.getLastRowNum()).isEqualTo(1);
            assertThat(sheet.getRow(1).getCell(0).getStringCellValue()).isEqualTo("2024-06");
            assertThat(sheet.getRow(1).getCell(2).getStringCellValue()).isEqualTo("13600.00");
        }
    }

    @Test void reportExportIncludesMoreThanOnePageOfMonthlyGroups() throws Exception {
        LocalDate firstMonth = LocalDate.of(2010, 1, 1);
        for (int index = 0; index < 101; index++) {
            LocalDate orderDate = firstMonth.plusMonths(index);
            jdbc.update("""
                INSERT INTO sales_order(
                    order_no, customer_id, total_amount, order_date, delivery_date, status,
                    remark, created_by, created_at, updated_at
                ) VALUES(?, 1, 100, ?, ?, 'PENDING_REVIEW', '', 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                """, "SO-REPORT-" + index, orderDate, orderDate);
        }

        MvcResult result = mvc.perform(get("/api/export/reports")
                .param("startDate", firstMonth.toString())
                .param("endDate", firstMonth.plusMonths(100).toString())
                .header("Authorization", "Bearer " + token()))
            .andExpect(status().isOk())
            .andReturn();

        try (XSSFWorkbook workbook = new XSSFWorkbook(
                new ByteArrayInputStream(result.getResponse().getContentAsByteArray()))) {
            var sheet = workbook.getSheetAt(0);
            assertThat(sheet.getLastRowNum()).isEqualTo(101);
            assertThat(sheet.getRow(101).getCell(0).getStringCellValue()).isEqualTo("2010-01");
        }
    }

    @Test void salesOrderTotalIsCalculatedFromValidatedLineItems() throws Exception {
        String payload = """
            {"customerId":1,"orderDate":"2024-07-01","deliveryDate":"2024-07-10","remark":"集成测试","items":[
              {"itemId":1,"quantity":2,"unitPrice":100,"discount":90},
              {"itemId":2,"quantity":1,"unitPrice":50,"discount":100}
            ]}
            """;
        mvc.perform(post("/api/sales/orders").header("Authorization", "Bearer " + token())
                .contentType(MediaType.APPLICATION_JSON).content(payload))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.totalAmount").value(230))
            .andExpect(jsonPath("$.data.items.length()").value(2))
            .andExpect(jsonPath("$.data.items[0].amount").value(180));
        Integer auditCount = jdbc.queryForObject("SELECT COUNT(*) FROM sys_audit_log WHERE action='sales.create' AND target_id=? AND detail LIKE 'status=200%'", Integer.class, 3L);
        assertThat(auditCount).isEqualTo(1);
    }

    @Test void salesProductSnapshotsRemainStableAndLegacyRowsFallback() throws Exception {
        String authorization = "Bearer " + token();
        String payload = """
            {"customerId":1,"orderDate":"2024-07-01","deliveryDate":"2024-07-10","items":[
              {"itemId":1,"quantity":1,"unitPrice":100,"discount":100}
            ]}
            """;
        MvcResult created = mvc.perform(post("/api/sales/orders").header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON).content(payload))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.items[0].productName").value("标准控制柜"))
            .andReturn();
        long orderId = objectMapper.readTree(created.getResponse().getContentAsString()).path("data").path("id").asLong();
        assertThat(jdbc.queryForObject("""
            SELECT COUNT(*) FROM sales_order_item
            WHERE order_id = ? AND created_at IS NOT NULL AND updated_at IS NOT NULL
            """, Integer.class, orderId)).isEqualTo(1);
        mvc.perform(put("/api/sales/orders/{id}", orderId).header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON).content(payload))
            .andExpect(status().isOk());
        assertThat(jdbc.queryForObject("""
            SELECT COUNT(*) FROM sales_order_item
            WHERE order_id = ? AND created_at IS NOT NULL AND updated_at IS NOT NULL
            """, Integer.class, orderId)).isEqualTo(1);

        jdbc.update("""
            UPDATE inventory_item
            SET product_name='已修改控制柜', sku='FG-CABINET-CHANGED', model_code='CHANGED-01',
                series_name='已修改系列', material='已修改材料', color='已修改颜色',
                specification='已修改规格', image_url='https://example.invalid/changed.png'
            WHERE id=1
            """);

        mvc.perform(get("/api/sales/orders/{id}", orderId).header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.items[0].productName").value("标准控制柜"))
            .andExpect(jsonPath("$.data.items[0].sku").value("FG-CABINET-001"))
            .andExpect(jsonPath("$.data.items[0].modelCode").value("CAB-01"));

        jdbc.update("""
            UPDATE sales_order_item
            SET product_name_snapshot=NULL, sku_snapshot=NULL, model_code_snapshot=NULL,
                series_name_snapshot=NULL, material_snapshot=NULL, color_snapshot=NULL,
                specification_snapshot=NULL, image_url_snapshot=NULL
            WHERE id=1
            """);
        mvc.perform(get("/api/sales/orders/1").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.items[0].productName").value("已修改控制柜"))
            .andExpect(jsonPath("$.data.items[0].sku").value("FG-CABINET-CHANGED"));
    }

    @Test void passwordChangeRejectsOldPasswordAndAcceptsNewPassword() throws Exception {
        String adminToken = token();
        mvc.perform(post("/api/auth/change-password").header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                 .content("{\"oldPassword\":\"123456\",\"newPassword\":\"654321\"}"))
            .andExpect(status().isOk());

        mvc.perform(get("/api/sales/orders").header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isUnauthorized());

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"admin\",\"password\":\"123456\"}"))
            .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"admin\",\"password\":\"654321\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.token").isNotEmpty());
    }

    @Test void disablingUserImmediatelyRevokesAnExistingToken() throws Exception {
        String viewerToken = token("report_viewer", "123456");
        mvc.perform(post("/api/system/users/2/disable").header("Authorization", "Bearer " + token()))
            .andExpect(status().isOk());

        mvc.perform(get("/api/reports/sales/summary").header("Authorization", "Bearer " + viewerToken))
            .andExpect(status().isUnauthorized());
    }

    @Test void disablingRoleImmediatelyRemovesItsPermissions() throws Exception {
        String viewerToken = token("report_viewer", "123456");
        jdbc.update("UPDATE sys_role SET status='DISABLED', updated_at=CURRENT_TIMESTAMP WHERE id=2");

        mvc.perform(get("/api/reports/sales/summary").header("Authorization", "Bearer " + viewerToken))
            .andExpect(status().isForbidden());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"report_viewer\",\"password\":\"123456\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.user.roles").isEmpty())
            .andExpect(jsonPath("$.data.user.permissions").isEmpty());
    }

    @Test void businessWritesUseTheAuthenticatedUserIdentity() throws Exception {
        jdbc.update("INSERT INTO sys_user(id,username,real_name,phone,password_hash,dept_id,status,last_login_at,created_at,updated_at) VALUES(3,'operator','业务操作员','13800000003',(SELECT password_hash FROM sys_user WHERE id=1),2,'ACTIVE',NULL,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)");
        jdbc.update("INSERT INTO sys_user_role(user_id,role_id) VALUES(3,1)");
        String operatorToken = token("operator", "123456");
        String payload = """
            {"customerId":1,"orderDate":"2024-07-01","deliveryDate":"2024-07-10","items":[
              {"itemId":1,"quantity":1,"unitPrice":100,"discount":100}
            ]}
            """;

        MvcResult created = mvc.perform(post("/api/sales/orders").header("Authorization", "Bearer " + operatorToken)
                .contentType(MediaType.APPLICATION_JSON).content(payload))
            .andExpect(status().isOk()).andReturn();
        long orderId = objectMapper.readTree(created.getResponse().getContentAsString()).path("data").path("id").asLong();
        assertThat(jdbc.queryForObject("SELECT created_by FROM sales_order WHERE id=?", Long.class, orderId)).isEqualTo(3L);

        mvc.perform(post("/api/inventory/stock-in").header("Authorization", "Bearer " + operatorToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"itemId\":1,\"quantity\":1}"))
            .andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT operator_id FROM inventory_transaction ORDER BY id DESC LIMIT 1", Long.class)).isEqualTo(3L);
    }

    @Test void reportOnlyUserCanReadReportsButCannotCreateSalesOrders() throws Exception {
        String reportToken = token("report_viewer", "123456");
        mvc.perform(get("/api/reports/sales/summary").header("Authorization", "Bearer " + reportToken))
            .andExpect(status().isOk());
        String validPayload = """
            {"customerId":1,"orderDate":"2024-07-01","deliveryDate":"2024-07-10","items":[
              {"itemId":1,"quantity":1,"unitPrice":100,"discount":100}
            ]}
            """;
        mvc.perform(post("/api/sales/orders").header("Authorization", "Bearer " + reportToken)
                .contentType(MediaType.APPLICATION_JSON).content(validPayload))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/export/users").header("Authorization", "Bearer " + reportToken))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/export/reports").header("Authorization", "Bearer " + reportToken))
            .andExpect(status().isOk());
    }

    @Test void userResponsesNeverExposePasswordHashes() throws Exception {
        String authorization = "Bearer " + token();
        mvc.perform(get("/api/system/users").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.records[0].passwordHash").doesNotExist());
        mvc.perform(get("/api/system/users/1").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.passwordHash").doesNotExist());
    }

    @Test void salesReportReturnsCostsAndAppliesAllSupportedFilters() throws Exception {
        String authorization = "Bearer " + token();
        mvc.perform(get("/api/reports/sales/trend").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].costAmount").value(109400));
        mvc.perform(get("/api/reports/sales/summary")
                .param("customer", "北京")
                .param("category", "电气设备")
                .param("salesperson", "张管理员")
                .param("startDate", "2024-06-01")
                .param("endDate", "2024-06-01")
                .header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.salesAmount").value(13600))
            .andExpect(jsonPath("$.data.costAmount").value(53600));
        mvc.perform(get("/api/reports/sales/summary?startDate=2030-01-01").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.salesAmount").value(0))
            .andExpect(jsonPath("$.data.orderCount").value(0));
    }

    private String token() throws Exception {
        return token("admin", "123456");
    }

    private String token(String username, String password) throws Exception {
        String payload = objectMapper.writeValueAsString(java.util.Map.of("username", username, "password", password));
        MvcResult result=mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(payload)).andReturn();
        JsonNode json=objectMapper.readTree(result.getResponse().getContentAsString()); return json.path("data").path("token").asText();
    }

    private List<Integer> runConcurrently(int taskCount, ThrowingIntSupplier operation) throws Exception {
        var executor = Executors.newFixedThreadPool(taskCount);
        var ready = new CountDownLatch(taskCount);
        var start = new CountDownLatch(1);
        List<Future<Integer>> futures = new ArrayList<>();
        try {
            for (int index = 0; index < taskCount; index++) {
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();
                    return operation.getAsInt();
                }));
            }
            ready.await();
            start.countDown();
            List<Integer> results = new ArrayList<>();
            for (Future<Integer> future : futures) results.add(future.get());
            return results;
        } finally {
            executor.shutdownNow();
        }
    }

    @FunctionalInterface
    private interface ThrowingIntSupplier { int getAsInt() throws Exception; }
}
