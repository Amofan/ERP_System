package com.example.erp.bom;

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
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.example.erp.bom.service.ProductBomService;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = {"classpath:schema-test.sql", "classpath:data-test.sql"}, executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
class ProductBomIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired JdbcTemplate jdbc;
    @Autowired ProductBomService service;
    @Autowired PlatformTransactionManager transactionManager;

    @Test
    void draftLifecycleKeepsOnlyOneActiveVersionPerFinishedProduct() throws Exception {
        String auth = bearer(token("admin"));
        JsonNode v1 = create(auth, request(1L, "V1", List.of(item(4L, 2.5, 3), item(5L, 4, 0))));

        Map<String, Object> updated = request(1L, "V1", List.of(item(4L, 2.75, 3)));
        updated.put("rowVersion", v1.path("rowVersion").asInt());
        mvc.perform(put("/api/boms/{id}", v1.path("id").asLong()).header("Authorization", auth)
                .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(updated)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.items[0].quantity").value(2.75))
            .andExpect(jsonPath("$.data.rowVersion").value(1));

        mvc.perform(post("/api/boms/{id}/activate", v1.path("id").asLong()).header("Authorization", auth))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("ACTIVE"));
        mvc.perform(get("/api/boms/products/1/active").header("Authorization", auth))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.versionNo").value("V1"));

        JsonNode v2 = create(auth, request(1L, "V2", List.of(item(4L, 3, 5))));
        mvc.perform(post("/api/boms/{id}/activate", v2.path("id").asLong()).header("Authorization", auth))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("ACTIVE"));
        mvc.perform(get("/api/boms/{id}", v1.path("id").asLong()).header("Authorization", auth))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("ARCHIVED"));
        mvc.perform(post("/api/boms/{id}/archive", v2.path("id").asLong()).header("Authorization", auth))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("ARCHIVED"));
    }

    @Test
    void invalidBomReferencesAndValuesAreRejected() throws Exception {
        String auth = bearer(token("admin"));
        createExpecting(auth, request(4L, "BAD-PRODUCT", List.of(item(5L, 1, 0))), 400, "BOM 成品必须是启用的成品");
        createExpecting(auth, request(1L, "SELF", List.of(item(1L, 1, 0))), 400, "BOM 不能引用成品自身");
        createExpecting(auth, request(1L, "DUP", List.of(item(4L, 1, 0), item(4L, 2, 0))), 400, "BOM 物料不能重复");
        createExpecting(auth, request(1L, "ZERO", List.of(item(4L, 0, 0))), 400, "items[0].quantity：BOM 用量必须大于 0");
        createExpecting(auth, request(1L, "LOSS", List.of(item(4L, 1, 101))), 400, "items[0].lossRate：损耗率必须在 0 到 100 之间");
        createExpecting(auth, request(1L, "MISSING", List.of(item(999L, 1, 0))), 400, "BOM 物料不存在");
        createExpecting(auth, request(1L, "FINISHED-MATERIAL", List.of(item(2L, 1, 0))), 400, "BOM 明细只能选择启用的生产物料");
    }

    @Test
    void numericScaleAndSequenceContractsAreRejectedAtTheRequestBoundary() throws Exception {
        String auth = bearer(token("admin"));

        Map<String, Object> quantityScale = request(1L, "QUANTITY-SCALE", List.of(item(4L, 1, 0)));
        quantityScale.put("items", List.of(Map.of("materialItemId", 4, "quantity", new java.math.BigDecimal("1.00001"), "lossRate", 0, "unit", "件", "sequenceNo", 1)));
        createExpecting(auth, quantityScale, 400, "items[0].quantity：BOM 用量最多保留 4 位小数");

        Map<String, Object> lossScale = request(1L, "LOSS-SCALE", List.of(item(4L, 1, 0)));
        lossScale.put("items", List.of(Map.of("materialItemId", 4, "quantity", 1, "lossRate", new java.math.BigDecimal("1.00001"), "unit", "件", "sequenceNo", 1)));
        createExpecting(auth, lossScale, 400, "items[0].lossRate：损耗率最多保留 4 位小数");

        Map<String, Object> sequence = request(1L, "SEQUENCE-SCALE", List.of(item(4L, 1, 0)));
        sequence.put("items", List.of(Map.of("materialItemId", 4, "quantity", 1, "lossRate", 0, "unit", "件", "sequenceNo", 1.5)));
        createExpecting(auth, sequence, 400, "BOM 明细排序号必须为非负整数");
    }

    @Test
    void disabledMaterialsAreRejectedEvenWhenSubmittedDirectly() throws Exception {
        jdbc.update("UPDATE inventory_item SET status = 'DISABLED' WHERE id = 4");

        createExpecting(bearer(token("admin")), request(1L, "DISABLED-MATERIAL", List.of(item(4L, 1, 0))), 400,
            "BOM 明细只能选择启用的生产物料");
    }

    @Test
    void concurrentActivationKeepsOnlyOneActiveVersionPerFinishedProduct() throws Exception {
        long firstId = insertDraft("CONCURRENT-1", 4L);
        long secondId = insertDraft("CONCURRENT-2", 5L);
        CyclicBarrier barrier = new CyclicBarrier(2);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);

        try {
            Future<?> first = executor.submit(() -> transaction.executeWithoutResult(status -> {
                jdbc.queryForObject("SELECT id FROM product_bom WHERE id = ? FOR UPDATE", Long.class, firstId);
                await(barrier);
                service.activate(firstId);
            }));
            Future<?> second = executor.submit(() -> transaction.executeWithoutResult(status -> {
                jdbc.queryForObject("SELECT id FROM product_bom WHERE id = ? FOR UPDATE", Long.class, secondId);
                await(barrier);
                service.activate(secondId);
            }));

            first.get(10, TimeUnit.SECONDS);
            second.get(10, TimeUnit.SECONDS);
        } finally {
            executor.shutdownNow();
        }

        Integer activeCount = jdbc.queryForObject(
            "SELECT COUNT(*) FROM product_bom WHERE finished_item_id = 1 AND status = 'ACTIVE'", Integer.class);
        org.junit.jupiter.api.Assertions.assertEquals(1, activeCount);
    }

    @Test
    void activeVersionsAreReadOnlyAndStaleDraftUpdatesConflict() throws Exception {
        String auth = bearer(token("admin"));
        JsonNode active = create(auth, request(2L, "V1", List.of(item(4L, 1, 0))));
        mvc.perform(post("/api/boms/{id}/activate", active.path("id").asLong()).header("Authorization", auth))
            .andExpect(status().isOk());
        Map<String, Object> activeUpdate = request(2L, "V1", List.of(item(4L, 2, 0)));
        activeUpdate.put("rowVersion", 1);
        mvc.perform(put("/api/boms/{id}", active.path("id").asLong()).header("Authorization", auth)
                .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(activeUpdate)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("仅草稿 BOM 可编辑"));

        JsonNode draft = create(auth, request(2L, "V2", List.of(item(5L, 2, 0))));
        Map<String, Object> first = request(2L, "V2", List.of(item(5L, 3, 0)));
        first.put("rowVersion", draft.path("rowVersion").asInt());
        mvc.perform(put("/api/boms/{id}", draft.path("id").asLong()).header("Authorization", auth)
                .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(first)))
            .andExpect(status().isOk());
        mvc.perform(put("/api/boms/{id}", draft.path("id").asLong()).header("Authorization", auth)
                .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(first)))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.message").value("BOM 已被其他用户修改，请刷新后重试"));
    }

    private JsonNode create(String auth, Map<String, Object> request) throws Exception {
        MvcResult result = mvc.perform(post("/api/boms").header("Authorization", auth)
                .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk()).andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
    }

    private void createExpecting(String auth, Map<String, Object> request, int statusCode) throws Exception {
        mvc.perform(post("/api/boms").header("Authorization", auth)
                .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().is(statusCode));
    }

    private void createExpecting(String auth, Map<String, Object> request, int statusCode, String message) throws Exception {
        mvc.perform(post("/api/boms").header("Authorization", auth)
                .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().is(statusCode))
            .andExpect(jsonPath("$.message").value(message));
    }

    private Map<String, Object> request(Long finishedItemId, String versionNo, List<Map<String, Object>> items) {
        return new java.util.LinkedHashMap<>(Map.of(
            "finishedItemId", finishedItemId,
            "versionNo", versionNo,
            "effectiveDate", "2026-08-18",
            "remark", "结构测试",
            "items", items
        ));
    }

    private Map<String, Object> item(Long materialItemId, double quantity, double lossRate) {
        return Map.of("materialItemId", materialItemId, "quantity", quantity, "lossRate", lossRate, "unit", "件", "sequenceNo", 1);
    }

    private long insertDraft(String versionNo, long materialItemId) {
        jdbc.update("""
            INSERT INTO product_bom(finished_item_id, version_no, status, effective_date, remark, row_version, created_by, created_at, updated_at)
            VALUES (1, ?, 'DRAFT', CURRENT_DATE, '并发测试', 0, 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            """, versionNo);
        Long id = jdbc.queryForObject("SELECT id FROM product_bom WHERE finished_item_id = 1 AND version_no = ?", Long.class, versionNo);
        jdbc.update("""
            INSERT INTO product_bom_item(bom_id, material_item_id, quantity, loss_rate, unit, sequence_no, created_at, updated_at)
            VALUES (?, ?, 1.0000, 0.0000, '件', 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            """, id, materialItemId);
        return id;
    }

    private void await(CyclicBarrier barrier) {
        try {
            barrier.await(5, TimeUnit.SECONDS);
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private String token(String username) throws Exception {
        MvcResult result = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("username", username, "password", "123456"))))
            .andExpect(status().isOk()).andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("data").path("token").asText();
    }

    private String bearer(String token) { return "Bearer " + token; }
}
