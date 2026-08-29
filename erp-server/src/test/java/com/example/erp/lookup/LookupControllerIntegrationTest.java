package com.example.erp.lookup;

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
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = {"classpath:schema-test.sql", "classpath:data-test.sql"}, executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
class LookupControllerIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired JdbcTemplate jdbc;

    @Test
    @Transactional
    void lookupsReflectCurrentActiveMasterDataAndProductFacts() throws Exception {
        jdbc.update("INSERT INTO customer(id,customer_code,customer_name,status,created_at,updated_at) VALUES(10,'C-DYNAMIC','动态启用客户','ACTIVE',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)");
        jdbc.update("INSERT INTO customer(id,customer_code,customer_name,status,created_at,updated_at) VALUES(11,'C-HIDDEN','动态停用客户','DISABLED',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)");
        jdbc.update("INSERT INTO supplier(id,supplier_code,supplier_name,status,created_at,updated_at) VALUES(10,'S-DYNAMIC','动态启用供应商','ACTIVE',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)");
        jdbc.update("INSERT INTO supplier(id,supplier_code,supplier_name,status,created_at,updated_at) VALUES(11,'S-HIDDEN','动态停用供应商','DISABLED',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)");
        jdbc.update("DELETE FROM sys_user_role WHERE role_id=2");
        jdbc.update("DELETE FROM sys_role_permission WHERE role_id=2");
        jdbc.update("DELETE FROM sys_role WHERE id=2");
        jdbc.update("INSERT INTO sys_role(id,role_code,role_name,status,created_at,updated_at) VALUES(12,'REPORT_VIEWER','报表查看员','ACTIVE',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)");
        jdbc.update("INSERT INTO sys_role(id,role_code,role_name,status,created_at,updated_at) VALUES(10,'HIDDEN_ROLE','停用角色','DISABLED',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)");
        jdbc.update("INSERT INTO inventory_item(id,sku,product_name,category,unit_cost,quantity,available_quantity,warning_threshold,status,created_at,updated_at) VALUES(10,'P-DYNAMIC','动态商品','新分类',88.50,12,0,3,'OUT_OF_STOCK',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)");

        String authorization = bearer(token("admin"));
        mvc.perform(get("/api/lookups/customers").param("keyword", "动态").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.length()").value(1))
            .andExpect(jsonPath("$.data[0].value").value(10))
            .andExpect(jsonPath("$.data[0].label").value("动态启用客户"))
            .andExpect(jsonPath("$.data[0].code").value("C-DYNAMIC"))
            .andExpect(jsonPath("$.data[0].disabled").value(false));
        mvc.perform(get("/api/lookups/suppliers").param("keyword", "动态").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.length()").value(1))
            .andExpect(jsonPath("$.data[0].code").value("S-DYNAMIC"));
        mvc.perform(get("/api/lookups/roles").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[?(@.code == 'REPORT_VIEWER')].value").value(12))
            .andExpect(jsonPath("$.data[?(@.code == 'REPORT_VIEWER')].label").value("报表查看员"))
            .andExpect(jsonPath("$.data[?(@.code == 'HIDDEN_ROLE')]").isEmpty());
        mvc.perform(get("/api/lookups/categories").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[?(@.value == '新分类')].label").value("新分类"));
        mvc.perform(get("/api/lookups/products").param("keyword", "P-DYNAMIC").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.length()").value(1))
            .andExpect(jsonPath("$.data[0].value").value(10))
            .andExpect(jsonPath("$.data[0].label").value("动态商品"))
            .andExpect(jsonPath("$.data[0].code").value("P-DYNAMIC"))
            .andExpect(jsonPath("$.data[0].unitCost").value(88.5))
            .andExpect(jsonPath("$.data[0].availableQuantity").value(0))
            .andExpect(jsonPath("$.data[0].category").value("新分类"))
            .andExpect(jsonPath("$.data[0].disabled").value(true));
    }

    @Test
    void trimmedCategoryLookupValueFiltersAndGroupsEverySalesReportResult() throws Exception {
        jdbc.update("INSERT INTO inventory_item(id,sku,product_name,category,unit_cost,quantity,available_quantity,warning_threshold,status,created_at,updated_at) VALUES(10,'P-SPACED','空格分类商品', '  空格分类  ',25,10,10,2,'NORMAL',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)");
        jdbc.update("INSERT INTO inventory_item(id,sku,product_name,category,unit_cost,quantity,available_quantity,warning_threshold,status,created_at,updated_at) VALUES(11,'P-TRIMMED','规范分类商品','空格分类',25,10,10,2,'NORMAL',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)");
        jdbc.update("INSERT INTO sales_order(id,order_no,customer_id,total_amount,order_date,delivery_date,status,remark,created_by,created_at,updated_at) VALUES(10,'SO-TRIMMED-CATEGORY',1,150,'2024-07-03','2024-07-20','PENDING_REVIEW','',1,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)");
        jdbc.update("INSERT INTO sales_order_item(id,order_id,item_id,quantity,unit_price,discount,amount,created_at,updated_at) VALUES(10,10,10,2,50,100,100,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)");
        jdbc.update("INSERT INTO sales_order_item(id,order_id,item_id,quantity,unit_price,discount,amount,created_at,updated_at) VALUES(11,10,11,1,50,100,50,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)");
        String authorization = bearer(token("admin"));

        mvc.perform(get("/api/lookups/categories").param("keyword", "空格分类").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.length()").value(1))
            .andExpect(jsonPath("$.data[0].value").value("空格分类"));
        mvc.perform(get("/api/reports/sales/summary").param("category", "空格分类").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.salesAmount").value(150))
            .andExpect(jsonPath("$.data.costAmount").value(75))
            .andExpect(jsonPath("$.data.orderCount").value(1));
        mvc.perform(get("/api/reports/sales/details").param("category", "空格分类").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.total").value(1))
            .andExpect(jsonPath("$.data.records[0].month").value("2024-07"))
            .andExpect(jsonPath("$.data.records[0].salesAmount").value(150))
            .andExpect(jsonPath("$.data.records[0].costAmount").value(75));
        mvc.perform(get("/api/reports/sales/category").param("category", "空格分类").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.length()").value(1))
            .andExpect(jsonPath("$.data[0].name").value("空格分类"))
            .andExpect(jsonPath("$.data[0].value").value(150));
    }

    @Test
    void lookupKeywordsAreBoundCappedAndOrderedWithExactMatchesFirst() throws Exception {
        jdbc.update("INSERT INTO customer(id,customer_code,customer_name,status,created_at,updated_at) VALUES(10,'C-TARGET','目标客户','ACTIVE',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)");
        jdbc.update("INSERT INTO customer(id,customer_code,customer_name,status,created_at,updated_at) VALUES(11,'C-TARGET-BRANCH','目标客户分部','ACTIVE',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)");
        for (int index = 0; index < 105; index++) {
            jdbc.update("INSERT INTO customer(id,customer_code,customer_name,status,created_at,updated_at) VALUES(?,?,?,'ACTIVE',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)",
                100L + index, "C-BATCH-" + index, "批量客户" + index);
        }

        String authorization = bearer(token("admin"));
        mvc.perform(get("/api/lookups/customers").param("keyword", "目标客户").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].label").value("目标客户"));
        mvc.perform(get("/api/lookups/customers").param("keyword", "批量客户").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.length()").value(100));
        mvc.perform(get("/api/lookups/customers").param("keyword", "' OR 1=1 --").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").isEmpty());
    }

    @Test
    void endpointPermissionsMatchEachConsumerModule() throws Exception {
        createActor(10, "sales_lookup", "sales:order:list");
        createActor(11, "purchase_lookup", "purchase:order:list");
        createActor(12, "report_lookup", "reports:sales:view");
        createActor(13, "system_lookup", "system:user:list");

        mvc.perform(get("/api/lookups/customers")).andExpect(status().isUnauthorized());

        assertAccess(token("sales_lookup"), true, false, true, false, false, false, false);
        assertAccess(token("purchase_lookup"), false, true, false, false, false, false, false);
        assertAccess(token("report_lookup"), true, false, false, false, false, true, true);
        assertAccess(token("system_lookup"), false, false, false, true, true, false, false);
    }

    @Test
    void productLookupsAndBomPermissionsFollowBusinessRoles() throws Exception {
        createActor(20, "production_manager", "bom:list", "bom:create", "bom:update", "bom:activate", "bom:archive");
        String admin = bearer(token("admin"));

        mvc.perform(get("/api/lookups/finished-products").header("Authorization", admin))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.length()").value(3))
            .andExpect(jsonPath("$.data[?(@.itemType != 'FINISHED_GOOD')]").isEmpty())
            .andExpect(jsonPath("$.data[0].modelCode").isNotEmpty())
            .andExpect(jsonPath("$.data[0].seriesName").isNotEmpty());

        mvc.perform(get("/api/lookups/production-materials").header("Authorization", admin))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.length()").value(6))
            .andExpect(jsonPath("$.data[?(@.itemType == 'FINISHED_GOOD')]").isEmpty())
            .andExpect(jsonPath("$.data[0].unit").isNotEmpty());

        mvc.perform(get("/api/boms").header("Authorization", bearer(token("production_manager"))))
            .andExpect(status().isOk());
        mvc.perform(get("/api/boms").header("Authorization", bearer(token("report_viewer"))))
            .andExpect(status().isForbidden());
    }

    @Test
    void userWritesUseDepartmentAndActiveRoleIds() throws Exception {
        String authorization = bearer(token("admin"));
        String valid = """
            {"username":"lookup_user","realName":"Lookup用户","phone":"13600000008","departmentId":2,"roleId":2}
            """;
        mvc.perform(post("/api/system/users").header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON).content(valid))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.departmentId").value(2))
            .andExpect(jsonPath("$.data.departmentName").value("销售部"))
            .andExpect(jsonPath("$.data.roleId").value(2))
            .andExpect(jsonPath("$.data.roleCode").value("REPORT_VIEWER"))
            .andExpect(jsonPath("$.data.status").value("ACTIVE"));

        jdbc.update("INSERT INTO sys_role(id,role_code,role_name,status,created_at,updated_at) VALUES(10,'INACTIVE_ROLE','停用角色','DISABLED',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)");
        mvc.perform(post("/api/system/users").header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"bad_role\",\"realName\":\"停用角色用户\",\"phone\":\"13600000009\",\"departmentId\":2,\"roleId\":10}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("角色不存在或已停用"));
        mvc.perform(post("/api/system/users").header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"bad_dept\",\"realName\":\"错误部门用户\",\"phone\":\"13600000010\",\"departmentId\":999,\"roleId\":2}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("部门不存在"));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM sys_user WHERE username IN ('bad_role','bad_dept')", Integer.class)).isZero();
    }

    @Test
    void userUpdateChangesDepartmentAndRoleWhilePreservingOmittedStatus() throws Exception {
        createDisabledUpdateTarget();
        String authorization = bearer(token("admin"));

        mvc.perform(put("/api/system/users/10").header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"update_target\",\"realName\":\"更新后用户\",\"phone\":\"13600000011\",\"departmentId\":2,\"roleId\":2}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.departmentId").value(2))
            .andExpect(jsonPath("$.data.roleId").value(2))
            .andExpect(jsonPath("$.data.status").value("DISABLED"));

        assertThat(jdbc.queryForObject("SELECT dept_id FROM sys_user WHERE id=10", Long.class)).isEqualTo(2L);
        assertThat(jdbc.queryForObject("SELECT status FROM sys_user WHERE id=10", String.class)).isEqualTo("DISABLED");
        assertThat(jdbc.queryForObject("SELECT role_id FROM sys_user_role WHERE user_id=10", Long.class)).isEqualTo(2L);
    }

    @Test
    void userUpdateWithInactiveRoleRollsBackAllUserAndRoleChanges() throws Exception {
        createDisabledUpdateTarget();
        jdbc.update("INSERT INTO sys_role(id,role_code,role_name,status,created_at,updated_at) VALUES(10,'INACTIVE_UPDATE_ROLE','更新停用角色','DISABLED',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)");
        String authorization = bearer(token("admin"));

        mvc.perform(put("/api/system/users/10").header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"mutated_user\",\"realName\":\"不应保存\",\"phone\":\"13600000012\",\"departmentId\":2,\"roleId\":10,\"status\":\"ACTIVE\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("角色不存在或已停用"));

        assertDisabledUpdateTargetUnchanged();
    }

    @Test
    void userUpdateWithInvalidDepartmentLeavesUserAndRoleUnchanged() throws Exception {
        createDisabledUpdateTarget();
        String authorization = bearer(token("admin"));

        mvc.perform(put("/api/system/users/10").header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"mutated_user\",\"realName\":\"不应保存\",\"phone\":\"13600000013\",\"departmentId\":999,\"roleId\":2,\"status\":\"ACTIVE\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("部门不存在"));

        assertDisabledUpdateTargetUnchanged();
    }

    @Test
    void reportIdsTakePriorityWhileLegacyNameFiltersRemainSupported() throws Exception {
        jdbc.update("INSERT INTO sys_user(id,username,real_name,phone,password_hash,dept_id,status,last_login_at,created_at,updated_at) VALUES(10,'second_sales','第二销售员','13600000010',(SELECT password_hash FROM sys_user WHERE id=1),2,'ACTIVE',NULL,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)");
        jdbc.update("INSERT INTO sales_order(id,order_no,customer_id,total_amount,order_date,delivery_date,status,remark,created_by,created_at,updated_at) VALUES(10,'SO-ID-FILTER',2,999,'2024-06-03','2024-06-20','PENDING_REVIEW','',10,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)");
        jdbc.update("INSERT INTO sales_order_item(id,order_id,item_id,quantity,unit_price,discount,amount,created_at,updated_at) VALUES(10,10,1,1,999,100,999,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)");
        String authorization = bearer(token("admin"));

        mvc.perform(get("/api/reports/sales/summary")
                .param("customerId", "1").param("customer", "上海")
                .header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.salesAmount").value(23456));
        mvc.perform(get("/api/reports/sales/summary")
                .param("salespersonId", "10").param("salesperson", "张管理员")
                .header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.salesAmount").value(999));
        mvc.perform(get("/api/reports/sales/summary").param("customer", "北京").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.salesAmount").value(23456));
        mvc.perform(get("/api/reports/sales/summary").param("salesperson", "第二销售员").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.salesAmount").value(999));
    }

    private void assertAccess(String token, boolean customers, boolean suppliers, boolean products,
                              boolean roles, boolean departments, boolean categories, boolean salespersons) throws Exception {
        assertEndpoint(token, "/api/lookups/customers", customers);
        assertEndpoint(token, "/api/lookups/suppliers", suppliers);
        assertEndpoint(token, "/api/lookups/products", products);
        assertEndpoint(token, "/api/lookups/roles", roles);
        assertEndpoint(token, "/api/lookups/departments", departments);
        assertEndpoint(token, "/api/lookups/categories", categories);
        assertEndpoint(token, "/api/lookups/salespersons", salespersons);
    }

    private void assertEndpoint(String token, String endpoint, boolean allowed) throws Exception {
        mvc.perform(get(endpoint).header("Authorization", bearer(token)))
            .andExpect(allowed ? status().isOk() : status().isForbidden());
    }

    private void createActor(long id, String username, String... permissions) {
        jdbc.update("INSERT INTO sys_role(id,role_code,role_name,status,created_at,updated_at) VALUES(?,?,?,'ACTIVE',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)",
            id, "LOOKUP_" + id, "Lookup角色" + id);
        jdbc.update("INSERT INTO sys_user(id,username,real_name,phone,password_hash,dept_id,status,last_login_at,created_at,updated_at) VALUES(?,?,?,NULL,(SELECT password_hash FROM sys_user WHERE id=1),1,'ACTIVE',NULL,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)",
            id, username, "Lookup用户" + id);
        jdbc.update("INSERT INTO sys_user_role(user_id,role_id) VALUES(?,?)", id, id);
        for (String permission : permissions) {
            jdbc.update("INSERT INTO sys_role_permission(role_id,permission_id) SELECT ?,id FROM sys_permission WHERE permission_code=?", id, permission);
        }
    }

    private void createDisabledUpdateTarget() {
        jdbc.update("INSERT INTO sys_user(id,username,real_name,phone,password_hash,dept_id,status,last_login_at,created_at,updated_at) VALUES(10,'update_target','更新前用户','13600000010',(SELECT password_hash FROM sys_user WHERE id=1),1,'DISABLED',NULL,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)");
        jdbc.update("INSERT INTO sys_user_role(user_id,role_id) VALUES(10,1)");
    }

    private void assertDisabledUpdateTargetUnchanged() {
        assertThat(jdbc.queryForObject("SELECT username FROM sys_user WHERE id=10", String.class)).isEqualTo("update_target");
        assertThat(jdbc.queryForObject("SELECT real_name FROM sys_user WHERE id=10", String.class)).isEqualTo("更新前用户");
        assertThat(jdbc.queryForObject("SELECT phone FROM sys_user WHERE id=10", String.class)).isEqualTo("13600000010");
        assertThat(jdbc.queryForObject("SELECT dept_id FROM sys_user WHERE id=10", Long.class)).isEqualTo(1L);
        assertThat(jdbc.queryForObject("SELECT status FROM sys_user WHERE id=10", String.class)).isEqualTo("DISABLED");
        assertThat(jdbc.queryForObject("SELECT role_id FROM sys_user_role WHERE user_id=10", Long.class)).isEqualTo(1L);
    }

    private String token(String username) throws Exception {
        MvcResult result = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(java.util.Map.of("username", username, "password", "123456"))))
            .andExpect(status().isOk()).andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.path("data").path("token").asText();
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
