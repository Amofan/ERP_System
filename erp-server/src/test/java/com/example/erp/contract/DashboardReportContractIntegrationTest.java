package com.example.erp.contract;

import com.example.erp.dashboard.controller.DashboardController;
import com.example.erp.dashboard.service.DashboardService;
import com.example.erp.reports.controller.SalesReportController;
import com.example.erp.reports.service.SalesReportService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = {"classpath:schema-test.sql", "classpath:data-test.sql"}, executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
class DashboardReportContractIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired JdbcTemplate jdbc;

    @Test
    void dashboardAndReportPublicSignaturesDoNotExposeRawMaps() {
        List<Class<?>> responseBoundaries = List.of(
            DashboardController.class,
            DashboardService.class,
            SalesReportController.class,
            SalesReportService.class
        );

        Stream<Method> publicMethods = responseBoundaries.stream()
            .flatMap(type -> Arrays.stream(type.getDeclaredMethods()))
            .filter(method -> java.lang.reflect.Modifier.isPublic(method.getModifiers()));

        assertThat(publicMethods)
            .allSatisfy(method -> assertThat(method.getGenericReturnType().getTypeName())
                .as("%s#%s return type", method.getDeclaringClass().getSimpleName(), method.getName())
                .doesNotContain("Map"));
    }

    @Test
    void dashboardEndpointsExposeStableNamedFieldsAndJsonTypes() throws Exception {
        String authorization = "Bearer " + token();

        mvc.perform(get("/api/dashboard/summary").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.salesOrderAmount").isNumber())
            .andExpect(jsonPath("$.data.productionOrderCount").isNumber())
            .andExpect(jsonPath("$.data.salesMoMAvailable").isBoolean())
            .andExpect(jsonPath("$.data.productionMoMAvailable").isBoolean())
            .andExpect(jsonPath("$.data.metadata").doesNotExist());

        mvc.perform(get("/api/dashboard/sales-trend").param("range", "6m").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").isArray())
            .andExpect(jsonPath("$.data[0].month").isString())
            .andExpect(jsonPath("$.data[0].value").isNumber());

        mvc.perform(get("/api/dashboard/product-sales-ratio").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].name").isString())
            .andExpect(jsonPath("$.data[0].value").isNumber());

        mvc.perform(get("/api/dashboard/todo-list").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].label").isString())
            .andExpect(jsonPath("$.data[0].count").isNumber())
            .andExpect(jsonPath("$.data[0].color").isString());

        mvc.perform(get("/api/dashboard/recent-documents").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].id").isNumber())
            .andExpect(jsonPath("$.data[0].orderNo").isString())
            .andExpect(jsonPath("$.data[0].totalAmount").isNumber())
            .andExpect(jsonPath("$.data[0].orderDate").isString())
            .andExpect(jsonPath("$.data[0].metadata").doesNotExist());

        jdbc.update("UPDATE inventory_item SET status='WARNING' WHERE id=1");
        mvc.perform(get("/api/dashboard/inventory-alerts").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].id").isNumber())
            .andExpect(jsonPath("$.data[0].sku").isString())
            .andExpect(jsonPath("$.data[0].availableQuantity").isNumber())
            .andExpect(jsonPath("$.data[0].status").isString());
    }

    @Test
    void salesReportEndpointsExposeStableNamedFieldsAndJsonTypes() throws Exception {
        String authorization = "Bearer " + token();

        mvc.perform(get("/api/reports/sales/summary").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.salesAmount").isNumber())
            .andExpect(jsonPath("$.data.costAmount").isNumber())
            .andExpect(jsonPath("$.data.grossProfit").isNumber())
            .andExpect(jsonPath("$.data.grossMargin").isNumber())
            .andExpect(jsonPath("$.data.orderCount").isNumber())
            .andExpect(jsonPath("$.data.averageOrderValue").isNumber())
            .andExpect(jsonPath("$.data.metadata").doesNotExist());

        mvc.perform(get("/api/reports/sales/trend").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].month").isString())
            .andExpect(jsonPath("$.data[0].orderCount").isNumber())
            .andExpect(jsonPath("$.data[0].salesAmount").isNumber())
            .andExpect(jsonPath("$.data[0].costAmount").isNumber());

        mvc.perform(get("/api/reports/sales/category").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].name").isString())
            .andExpect(jsonPath("$.data[0].value").isNumber());

        mvc.perform(get("/api/reports/sales/customer-top").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].name").isString())
            .andExpect(jsonPath("$.data[0].value").isNumber());

        mvc.perform(get("/api/reports/sales/details").param("page", "1").param("pageSize", "10")
                .header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.total").isNumber())
            .andExpect(jsonPath("$.data.page").value(1))
            .andExpect(jsonPath("$.data.pageSize").value(10))
            .andExpect(jsonPath("$.data.records[0].month").isString())
            .andExpect(jsonPath("$.data.records[0].salesAmount").isNumber())
            .andExpect(jsonPath("$.data.records[0].grossMargin").isNumber())
            .andExpect(jsonPath("$.data.records[0].metadata").doesNotExist());
    }

    private String token() throws Exception {
        String payload = objectMapper.writeValueAsString(Map.of("username", "admin", "password", "123456"));
        String response = mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        JsonNode json = objectMapper.readTree(response);
        return json.path("data").path("token").asText();
    }
}
