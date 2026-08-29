package com.example.erp.inventory;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = {"classpath:schema-test.sql", "classpath:data-test.sql"}, executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
class InventoryItemIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper objectMapper;

    @Test
    void adminCreatesUpdatesAndFiltersProductCatalogItems() throws Exception {
        String authorization = bearer(token("admin"));
        Map<String, Object> payload = validPayload("FG-DESK-001", "书房系列");

        MvcResult created = mvc.perform(post("/api/inventory/items")
                .header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.itemType").value("FINISHED_GOOD"))
            .andExpect(jsonPath("$.data.quantity").value(0))
            .andExpect(jsonPath("$.data.availableQuantity").value(0))
            .andExpect(jsonPath("$.data.unitCost").value(1299.50))
            .andExpect(jsonPath("$.data.rowVersion").value(0))
            .andReturn();
        JsonNode item = objectMapper.readTree(created.getResponse().getContentAsString()).path("data");

        mvc.perform(get("/api/inventory/items")
                .header("Authorization", authorization)
                .param("itemType", "FINISHED_GOOD")
                .param("seriesName", "书房"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.records[?(@.sku == 'FG-DESK-001')].modelCode").value("CTRL-DESK-01"));

        payload.put("productName", "栖境书桌");
        payload.put("rowVersion", item.path("rowVersion").asInt());
        mvc.perform(put("/api/inventory/items/{id}", item.path("id").asLong())
                .header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.productName").value("栖境书桌"))
            .andExpect(jsonPath("$.data.rowVersion").value(1));

        mvc.perform(put("/api/inventory/items/{id}", item.path("id").asLong())
                .header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.message").value("产品资料已被其他用户修改，请刷新后重试"));
    }

    @Test
    void catalogWritesRejectInvalidInputDuplicateSkuAndMissingAuthority() throws Exception {
        String admin = bearer(token("admin"));
        mvc.perform(post("/api/inventory/items")
                .header("Authorization", bearer(token("report_viewer")))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validPayload("FG-NO-AUTH", "无权限"))))
            .andExpect(status().isForbidden());

        Map<String, Object> invalidType = validPayload("FG-BAD-TYPE", "非法类型");
        invalidType.put("itemType", "UNKNOWN");
        mvc.perform(post("/api/inventory/items").header("Authorization", admin)
                .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(invalidType)))
            .andExpect(status().isBadRequest());

        Map<String, Object> negative = validPayload("FG-NEGATIVE", "非法数值");
        negative.put("unitCost", new BigDecimal("-0.01"));
        negative.put("warningThreshold", -1);
        mvc.perform(post("/api/inventory/items").header("Authorization", admin)
                .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(negative)))
            .andExpect(status().isBadRequest());

        Map<String, Object> duplicate = validPayload("FG-CABINET-001", "重复 SKU");
        mvc.perform(post("/api/inventory/items").header("Authorization", admin)
                .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(duplicate)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("SKU 已存在"));
    }

    @Test
    void catalogWritesRejectIncompleteTypeSpecificFieldsAndUnsafeImageUrls() throws Exception {
        String admin = bearer(token("admin"));

        for (String missingField : new String[]{"modelCode", "seriesName", "specification"}) {
            Map<String, Object> incompleteFinishedGood = validPayload("FG-MISSING-" + missingField, "缺失属性");
            incompleteFinishedGood.put(missingField, "");
            mvc.perform(post("/api/inventory/items").header("Authorization", admin)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(incompleteFinishedGood)))
                .andExpect(status().isBadRequest());
        }

        Map<String, Object> materialWithoutCategory = materialPayload("MAT-NO-CATEGORY");
        materialWithoutCategory.put("category", "");
        mvc.perform(post("/api/inventory/items").header("Authorization", admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(materialWithoutCategory)))
            .andExpect(status().isBadRequest());

        Map<String, Object> materialWithoutUnit = materialPayload("MAT-NO-UNIT");
        materialWithoutUnit.put("unit", "");
        mvc.perform(post("/api/inventory/items").header("Authorization", admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(materialWithoutUnit)))
            .andExpect(status().isBadRequest());

        for (String imageUrl : new String[]{
            "javascript:alert(1)", "data:image/png;base64,AAAA", "http://example.com/a.png", "//example.com/a.png",
            "https://", "https://user@example.com/a.png"
        }) {
            Map<String, Object> unsafeImage = validPayload("FG-UNSAFE-" + Math.abs(imageUrl.hashCode()), "不安全图片");
            unsafeImage.put("imageUrl", imageUrl);
            mvc.perform(post("/api/inventory/items").header("Authorization", admin)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(unsafeImage)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("图片地址只允许项目内相对路径或 HTTPS"));
        }

        for (String imageUrl : new String[]{"", "/product-placeholder.svg", "/assets/a.png", "https://cdn.example.com/a.png"}) {
            Map<String, Object> safeImage = validPayload("FG-SAFE-" + Math.abs(imageUrl.hashCode()), "安全图片");
            safeImage.put("imageUrl", imageUrl);
            mvc.perform(post("/api/inventory/items").header("Authorization", admin)
                    .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(safeImage)))
                .andExpect(status().isOk());
        }
    }

    @Test
    void catalogUpdatesApplyTheSameTypeSpecificAndImageValidation() throws Exception {
        String admin = bearer(token("admin"));
        Map<String, Object> payload = validPayload("FG-UPDATE-VALIDATION", "更新校验");
        MvcResult created = mvc.perform(post("/api/inventory/items").header("Authorization", admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
            .andExpect(status().isOk())
            .andReturn();
        JsonNode item = objectMapper.readTree(created.getResponse().getContentAsString()).path("data");

        payload.put("rowVersion", item.path("rowVersion").asInt());
        payload.put("modelCode", "");
        payload.put("imageUrl", "javascript:alert(1)");
        mvc.perform(put("/api/inventory/items/{id}", item.path("id").asLong())
                .header("Authorization", admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
            .andExpect(status().isBadRequest());
    }

    private Map<String, Object> validPayload(String sku, String seriesName) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sku", sku);
        payload.put("productName", "模块化控制台");
        payload.put("itemType", "FINISHED_GOOD");
        payload.put("category", "工业设备");
        payload.put("modelCode", "CTRL-DESK-01");
        payload.put("seriesName", seriesName);
        payload.put("material", "冷轧钢板");
        payload.put("color", "工业灰");
        payload.put("specification", "1400 x 700 x 1200 mm");
        payload.put("unit", "台");
        payload.put("unitCost", new BigDecimal("1299.50"));
        payload.put("warningThreshold", 3);
        payload.put("imageUrl", "/assets/products/control-desk-01.png");
        return payload;
    }

    private Map<String, Object> materialPayload(String sku) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sku", sku);
        payload.put("productName", "冷轧钢板");
        payload.put("itemType", "RAW_MATERIAL");
        payload.put("category", "金属材料");
        payload.put("unit", "张");
        payload.put("unitCost", new BigDecimal("320.00"));
        payload.put("warningThreshold", 10);
        payload.put("imageUrl", "/assets/products/steel-sheet.png");
        return payload;
    }

    private String token(String username) throws Exception {
        MvcResult result = mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("username", username, "password", "123456"))))
            .andExpect(status().isOk()).andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("data").path("token").asText();
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
