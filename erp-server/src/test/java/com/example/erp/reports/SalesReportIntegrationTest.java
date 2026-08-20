package com.example.erp.reports;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = {"classpath:schema-test.sql", "classpath:data-test.sql"}, executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
class SalesReportIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired JdbcTemplate jdbc;
    @SpyBean JdbcTemplate jdbcSpy;

    private String authorization;

    @BeforeEach
    void setUp() throws Exception {
        authorization = "Bearer " + token();
    }

    @Test
    void exposesCompleteSalesReportContractAndProtectedPreciseExport() throws Exception {
        mvc.perform(get("/api/reports/sales/summary").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.salesAmount").isNumber())
            .andExpect(jsonPath("$.data.costAmount").isNumber())
            .andExpect(jsonPath("$.data.grossProfit").isNumber())
            .andExpect(jsonPath("$.data.grossMargin").isNumber())
            .andExpect(jsonPath("$.data.orderCount").isNumber())
            .andExpect(jsonPath("$.data.averageOrderValue").isNumber());
        mvc.perform(get("/api/reports/sales/trend").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].salesAmount").isNumber())
            .andExpect(jsonPath("$.data[0].costAmount").isNumber());
        mvc.perform(get("/api/reports/sales/export"))
            .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/reports/sales/export").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(header().string("Content-Type", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
            .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("filename*=UTF-8''%E9%94%80%E5%94%AE%E6%8A%A5%E8%A1%A8.xlsx")));
    }

    @Test
    void detailsPageInDatabaseAndExportAllGroups() throws Exception {
        jdbc.update("DELETE FROM sales_order_item");
        jdbc.update("DELETE FROM sales_order");
        for (int index = 0; index < 105; index++) {
            LocalDate orderDate = LocalDate.of(2015, 10, 1).plusMonths(index);
            jdbc.update("""
                INSERT INTO sales_order(order_no, customer_id, total_amount, order_date, delivery_date, status, remark, created_by, created_at, updated_at)
                VALUES (?, 1, 100, ?, ?, 'PENDING_REVIEW', '', 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                """, "REPORT-" + index, orderDate, orderDate.plusDays(1));
        }

        clearInvocations(jdbcSpy);
        mvc.perform(get("/api/reports/sales/details").param("page", "11").param("pageSize", "10").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.total").value(105))
            .andExpect(jsonPath("$.data.page").value(11))
            .andExpect(jsonPath("$.data.records.length()").value(5))
            .andExpect(jsonPath("$.data.records[0].month").value("2016-02"));
        verify(jdbcSpy, atLeastOnce()).query(
            argThat(sql -> sql.contains("LIMIT ? OFFSET ?")),
            any(RowMapper.class),
            any(Object[].class)
        );

        mvc.perform(get("/api/reports/sales/details").param("category", "不存在的分类").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.total").value(0))
            .andExpect(jsonPath("$.data.records").isEmpty());

        MvcResult export = mvc.perform(get("/api/reports/sales/export").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andReturn();
        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(export.getResponse().getContentAsByteArray()))) {
            assertThat(workbook.getSheetAt(0).getLastRowNum()).isEqualTo(105);
        }
    }

    private String token() throws Exception {
        String response = mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("username", "admin", "password", "123456"))))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        JsonNode json = objectMapper.readTree(response);
        return json.path("data").path("token").asText();
    }
}
