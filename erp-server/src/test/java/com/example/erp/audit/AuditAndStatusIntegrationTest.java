package com.example.erp.audit;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.MockMvcPrint;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc(print = MockMvcPrint.NONE, printOnlyOnFailure = false)
@ActiveProfiles("test")
@Sql(scripts = {"classpath:schema-test.sql", "classpath:data-test.sql"}, executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
class AuditAndStatusIntegrationTest {
    private static final String ENUM_ERROR = "状态值无效，允许值：ACTIVE, DISABLED";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired JdbcTemplate jdbc;

    @Test
    void customerCreateAndUpdateRejectUnknownStatusWithoutChangingData() throws Exception {
        String authorization = authorization("admin", "123456");
        int initialCount = count("customer");
        String originalName = jdbc.queryForObject("SELECT customer_name FROM customer WHERE id=1", String.class);

        mvc.perform(post("/api/customers")
                .header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content(customerPayload("C-INVALID", "非法客户", "13800009991", "UNKNOWN")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value(ENUM_ERROR));
        mvc.perform(put("/api/customers/1")
                .header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content(customerPayload("C0001", "不应写入", "13800009992", "UNKNOWN")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value(ENUM_ERROR));

        assertThat(count("customer")).isEqualTo(initialCount);
        assertThat(jdbc.queryForObject("SELECT customer_name FROM customer WHERE id=1", String.class)).isEqualTo(originalName);
    }

    @Test
    void supplierCreateAndUpdateRejectUnknownStatusWithoutChangingData() throws Exception {
        String authorization = authorization("admin", "123456");
        int initialCount = count("supplier");
        String originalName = jdbc.queryForObject("SELECT supplier_name FROM supplier WHERE id=1", String.class);

        mvc.perform(post("/api/suppliers")
                .header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content(supplierPayload("S-INVALID", "非法供应商", "13600009991", "UNKNOWN")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value(ENUM_ERROR));
        mvc.perform(put("/api/suppliers/1")
                .header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content(supplierPayload("S0001", "不应写入", "13600009992", "UNKNOWN")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value(ENUM_ERROR));

        assertThat(count("supplier")).isEqualTo(initialCount);
        assertThat(jdbc.queryForObject("SELECT supplier_name FROM supplier WHERE id=1", String.class)).isEqualTo(originalName);
    }

    @Test
    void userCreateAndUpdateRejectUnknownStatusWithoutChangingData() throws Exception {
        String authorization = authorization("admin", "123456");
        int initialCount = count("sys_user");
        String originalName = jdbc.queryForObject("SELECT real_name FROM sys_user WHERE id=2", String.class);

        mvc.perform(post("/api/system/users")
                .header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content(userPayload("invalid_user", "非法用户", "13700009991", "UNKNOWN")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value(ENUM_ERROR));
        mvc.perform(put("/api/system/users/2")
                .header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content(userPayload("report_viewer", "不应写入", "13700009992", "UNKNOWN")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value(ENUM_ERROR));

        assertThat(count("sys_user")).isEqualTo(initialCount);
        assertThat(jdbc.queryForObject("SELECT real_name FROM sys_user WHERE id=2", String.class)).isEqualTo(originalName);
    }

    @Test
    void masterDataPhonesUseTheSharedFrontendFormat() throws Exception {
        String authorization = authorization("admin", "123456");

        mvc.perform(post("/api/customers").header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content(customerPayload("C-PHONE", "手机号校验客户", "12345", "ACTIVE")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("联系电话格式不正确")));
        mvc.perform(post("/api/suppliers").header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content(supplierPayload("S-PHONE", "手机号校验供应商", "12345", "ACTIVE")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("联系电话格式不正确")));
        mvc.perform(post("/api/system/users").header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content(userPayload("phone_invalid", "手机号校验用户", "12345", "ACTIVE")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("手机号格式不正确")));

        mvc.perform(post("/api/customers").header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content(customerPayload("C-LANDLINE", "座机客户", "010-12345678", null)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("ACTIVE"));
    }

    @Test
    void successfulUpdateRecordsStableActionAndPathTargetExactlyOnce() throws Exception {
        String authorization = authorization("admin", "123456");

        mvc.perform(put("/api/customers/1").header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content(customerPayload("C0001", "审计更新客户", "13800001001", "ACTIVE")))
            .andExpect(status().isOk());

        Map<String, Object> audit = singleAudit("customer.update");
        assertThat(((Number) audit.get("target_id")).longValue()).isEqualTo(1L);
        assertSafeDetail(audit.get("detail"), 200);
    }

    @Test
    void successfulCreateRecordsReturnedIdAndDoesNotLeakItToTheNextRequest() throws Exception {
        String authorization = authorization("admin", "123456");
        MvcResult result = mvc.perform(post("/api/customers").header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content(customerPayload("C-AUDIT", "审计新增客户", "13800009993", null)))
            .andExpect(status().isOk())
            .andReturn();
        long createdId = objectMapper.readTree(result.getResponse().getContentAsString()).path("data").path("id").asLong();

        Map<String, Object> successAudit = singleAudit("customer.create");
        assertThat(((Number) successAudit.get("target_id")).longValue()).isEqualTo(createdId);
        assertSafeDetail(successAudit.get("detail"), 200);

        mvc.perform(post("/api/customers").header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content(customerPayload("C-BAD", "", "13800009994", "ACTIVE")))
            .andExpect(status().isBadRequest());

        List<Map<String, Object>> audits = audits("customer.create");
        assertThat(audits).hasSize(2);
        assertThat(audits.get(1).get("target_id")).isNull();
        assertSafeDetail(audits.get(1).get("detail"), 400);
    }

    @Test
    void forbiddenWriteIsAuditedOnceWithoutCredentials() throws Exception {
        String authorization = authorization("report_viewer", "123456");

        mvc.perform(post("/api/customers")
                .header("Authorization", authorization)
                .header("Cookie", "session=must-not-be-recorded")
                .contentType(MediaType.APPLICATION_JSON)
                .content(customerPayload("C-FORBIDDEN", "无权限客户", "13800009995", "ACTIVE")))
            .andExpect(status().isForbidden());

        Map<String, Object> audit = singleAudit("customer.create");
        assertThat(audit.get("target_id")).isNull();
        assertSafeDetail(audit.get("detail"), 403);
    }

    @Test
    void failedLoginIsAuditedOnceWithoutPasswordOrTokenMaterial() throws Exception {
        mvc.perform(post("/api/auth/login")
                .header("Authorization", "Bearer must-not-be-recorded")
                .header("Cookie", "session=must-not-be-recorded")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"admin\",\"password\":\"must-not-be-recorded\"}"))
            .andExpect(status().isUnauthorized());

        Map<String, Object> audit = singleAudit("auth.login");
        assertThat(audit.get("target_id")).isNull();
        assertSafeDetail(audit.get("detail"), 401);
    }

    @Test
    void omittedUpdateStatusPreservesDisabledMasterData() throws Exception {
        String authorization = authorization("admin", "123456");
        jdbc.update("UPDATE customer SET status='DISABLED' WHERE id=1");
        jdbc.update("UPDATE supplier SET status='DISABLED' WHERE id=1");
        jdbc.update("UPDATE sys_user SET status='DISABLED' WHERE id=2");

        mvc.perform(put("/api/customers/1").header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content(customerPayload("C0001", "保留停用客户", "13800001001", null)))
            .andExpect(status().isOk());
        mvc.perform(put("/api/suppliers/1").header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content(supplierPayload("S0001", "保留停用供应商", "13600002001", null)))
            .andExpect(status().isOk());
        mvc.perform(put("/api/system/users/2").header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content(userPayload("report_viewer", "保留停用用户", "13800000001", null, 2L)))
            .andExpect(status().isOk());

        assertThat(jdbc.queryForObject("SELECT status FROM customer WHERE id=1", String.class)).isEqualTo("DISABLED");
        assertThat(jdbc.queryForObject("SELECT status FROM supplier WHERE id=1", String.class)).isEqualTo("DISABLED");
        assertThat(jdbc.queryForObject("SELECT status FROM sys_user WHERE id=2", String.class)).isEqualTo("DISABLED");
    }

    @Test
    void userUpdateDistinguishesProfileAndRoleChangeActions() throws Exception {
        String authorization = authorization("admin", "123456");

        mvc.perform(put("/api/system/users/2").header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content(userPayload("report_viewer", "普通资料更新", "13800000001", null, 2L)))
            .andExpect(status().isOk());

        Map<String, Object> updateAudit = singleAudit("user.update");
        assertThat(((Number) updateAudit.get("target_id")).longValue()).isEqualTo(2L);

        mvc.perform(put("/api/system/users/2").header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content(userPayload("report_viewer", "角色变更", "13800000001", null, 1L)))
            .andExpect(status().isOk());

        Map<String, Object> roleAudit = singleAudit("user.role_change");
        assertThat(((Number) roleAudit.get("target_id")).longValue()).isEqualTo(2L);
    }

    @Test
    void inventoryAuditUsesReturnedItemId() throws Exception {
        String authorization = authorization("admin", "123456");

        mvc.perform(post("/api/inventory/stock-in").header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"itemId\":1,\"quantity\":1}"))
            .andExpect(status().isOk());

        Map<String, Object> audit = singleAudit("inventory.stock_in");
        assertThat(((Number) audit.get("target_id")).longValue()).isEqualTo(1L);
    }

    @Test
    void bomLifecycleAuditsTargetAndStatusWithoutLeakingRequestDetails() throws Exception {
        String authorization = authorization("admin", "123456");
        String createPayload = """
            {"finishedItemId":1,"versionNo":"AUDIT-V1","effectiveDate":"2026-08-20",
             "remark":"不得进入审计详情的完整备注",
             "items":[{"materialItemId":4,"quantity":2.5000,"lossRate":3.0000,"unit":"张","sequenceNo":1}]}
            """;
        MvcResult created = mvc.perform(post("/api/boms").header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON).content(createPayload))
            .andExpect(status().isOk()).andReturn();
        JsonNode bom = objectMapper.readTree(created.getResponse().getContentAsString()).path("data");
        long bomId = bom.path("id").asLong();

        String updatePayload = """
            {"finishedItemId":1,"versionNo":"AUDIT-V1","effectiveDate":"2026-08-20",
             "remark":"更新后仍不得进入审计详情","rowVersion":%d,
             "items":[{"materialItemId":5,"quantity":1.0000,"lossRate":0.0000,"unit":"台","sequenceNo":1}]}
            """.formatted(bom.path("rowVersion").asInt());
        mvc.perform(put("/api/boms/{id}", bomId).header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON).content(updatePayload))
            .andExpect(status().isOk());
        mvc.perform(post("/api/boms/{id}/activate", bomId).header("Authorization", authorization))
            .andExpect(status().isOk());
        mvc.perform(post("/api/boms/{id}/archive", bomId).header("Authorization", authorization))
            .andExpect(status().isOk());

        for (String action : List.of("bom.create", "bom.update", "bom.activate", "bom.archive")) {
            Map<String, Object> audit = singleAudit(action);
            assertThat(((Number) audit.get("target_id")).longValue()).isEqualTo(bomId);
            assertSafeDetail(audit.get("detail"), 200);
            assertThat(String.valueOf(audit.get("detail")))
                .doesNotContain("不得进入", "materialItemId", "quantity", "lossRate");
        }
    }

    private String authorization(String username, String password) throws Exception {
        MvcResult result = mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("username", username, "password", password))))
            .andExpect(status().isOk())
            .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return "Bearer " + json.path("data").path("token").asText();
    }

    private Map<String, Object> singleAudit(String action) {
        List<Map<String, Object>> rows = audits(action);
        assertThat(rows).as("one audit row per request for %s", action).hasSize(1);
        return rows.get(0);
    }

    private List<Map<String, Object>> audits(String action) {
        return jdbc.queryForList("SELECT target_id, detail FROM sys_audit_log WHERE action=? ORDER BY id", action);
    }

    private int count(String table) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
    }

    private void assertSafeDetail(Object value, int status) {
        String detail = String.valueOf(value);
        assertThat(detail).contains("status=" + status);
        assertThat(detail.toLowerCase())
            .doesNotContain("password", "authorization", "cookie", "token", "jwt")
            .doesNotContain("select ", "insert ", "update ", "delete ");
    }

    private String customerPayload(String code, String name, String phone, String status) throws Exception {
        return objectMapper.writeValueAsString(payload(
            "customerCode", code, "customerName", name, "customerType", "科技企业",
            "contactName", "测试联系人", "phone", phone, "status", status,
            "address", "测试地址", "remark", "测试备注"));
    }

    private String supplierPayload(String code, String name, String phone, String status) throws Exception {
        return objectMapper.writeValueAsString(payload(
            "supplierCode", code, "supplierName", name, "supplierType", "原材料供应商",
            "contactName", "测试联系人", "phone", phone, "status", status,
            "address", "测试地址", "remark", "测试备注"));
    }

    private String userPayload(String username, String realName, String phone, String status) throws Exception {
        return userPayload(username, realName, phone, status, 1L);
    }

    private String userPayload(String username, String realName, String phone, String status, Long roleId) throws Exception {
        return objectMapper.writeValueAsString(payload(
            "username", username, "realName", realName, "phone", phone,
            "departmentId", 2L, "roleId", roleId, "status", status));
    }

    private Map<String, Object> payload(Object... values) {
        Map<String, Object> result = new java.util.LinkedHashMap<>();
        for (int index = 0; index < values.length; index += 2) {
            if (values[index + 1] != null) result.put(String.valueOf(values[index]), values[index + 1]);
        }
        return result;
    }
}
