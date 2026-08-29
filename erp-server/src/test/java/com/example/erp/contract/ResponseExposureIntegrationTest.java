package com.example.erp.contract;

import com.example.erp.common.PageResult;
import com.example.erp.common.vo.DictionaryOptionVO;
import com.example.erp.common.vo.LookupOptionVO;
import com.example.erp.common.vo.PageVOMapper;
import com.example.erp.customer.controller.CustomerController;
import com.example.erp.finance.controller.ReceivableController;
import com.example.erp.inventory.controller.InventoryController;
import com.example.erp.inventory.vo.InventoryItemVO;
import com.example.erp.customer.vo.CustomerVO;
import com.example.erp.finance.vo.ReceivableStatisticsVO;
import com.example.erp.finance.vo.ReceivableVO;
import com.example.erp.production.controller.ProductionOrderController;
import com.example.erp.production.vo.ProductionOrderVO;
import com.example.erp.purchase.controller.PurchaseOrderController;
import com.example.erp.purchase.vo.PurchaseOrderVO;
import com.example.erp.sales.controller.SalesOrderController;
import com.example.erp.sales.vo.SalesOrderItemVO;
import com.example.erp.sales.vo.SalesOrderVO;
import com.example.erp.supplier.controller.SupplierController;
import com.example.erp.supplier.vo.SupplierVO;
import com.example.erp.system.controller.SysUserController;
import com.example.erp.system.mapper.SysUserMapper;
import com.example.erp.system.vo.SysUserVO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.jdbc.core.JdbcTemplate;

import java.lang.reflect.Method;
import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = {"classpath:schema-test.sql", "classpath:data-test.sql"}, executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
class ResponseExposureIntegrationTest {
    @Autowired MockMvc mockMvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired SysUserMapper sysUserMapper;

    @Test
    void pageMapperPreservesMetadataAndRecordOrder() {
        PageResult<Source> source = PageResult.of(
            25,
            List.of(new Source(2L, "second"), new Source(1L, "first")),
            3,
            10
        );

        PageResult<Target> mapped = PageVOMapper.map(source, item -> new Target(item.id()));

        assertThat(mapped.total()).isEqualTo(source.total());
        assertThat(mapped.page()).isEqualTo(source.page());
        assertThat(mapped.pageSize()).isEqualTo(source.pageSize());
        assertThat(mapped.records()).extracting(Target::id).containsExactly(2L, 1L);
        assertThat(mapped.records()).isNotSameAs(source.records());
    }

    @Test
    void lookupOptionExposesStableFields() {
        LookupOptionVO option = new LookupOptionVO(7L, "启用客户", "C0007", false);

        assertThat(option.value()).isEqualTo(7L);
        assertThat(option.label()).isEqualTo("启用客户");
        assertThat(option.code()).isEqualTo("C0007");
        assertThat(option.disabled()).isFalse();
    }

    @Test
    void dictionaryOptionExposesStableFields() {
        DictionaryOptionVO option = new DictionaryOptionVO("ACTIVE", "启用");

        assertThat(option.value()).isEqualTo("ACTIVE");
        assertThat(option.label()).isEqualTo("启用");
    }

    @Test
    void businessDetailsExposeDisplayLabelsAndUsersNeverExposePasswordHash() throws Exception {
        String authorization = "Bearer " + token();

        mockMvc.perform(get("/api/system/users").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.records[0].passwordHash").doesNotExist())
            .andExpect(jsonPath("$.data.records[0].departmentName").isNotEmpty())
            .andExpect(jsonPath("$.data.records[0].roleCode").isNotEmpty());
        mockMvc.perform(get("/api/sales/orders/1").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.customerName").isNotEmpty())
            .andExpect(jsonPath("$.data.items[0].productName").isNotEmpty())
            .andExpect(jsonPath("$.data.items[0].sku").isNotEmpty())
            .andExpect(jsonPath("$.data.items[0].modelCode").isNotEmpty())
            .andExpect(jsonPath("$.data.items[0].seriesName").isNotEmpty())
            .andExpect(jsonPath("$.data.items[0].material").isNotEmpty())
            .andExpect(jsonPath("$.data.items[0].color").isNotEmpty())
            .andExpect(jsonPath("$.data.items[0].specification").isNotEmpty())
            .andExpect(jsonPath("$.data.items[0].unitCost").doesNotExist());
        mockMvc.perform(get("/api/purchase/orders/1").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.supplierName").isNotEmpty());
        mockMvc.perform(get("/api/finance/receivables/1").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.customerName").isNotEmpty());
    }

    @Test
    void completeVoContractKeepsRequiredFieldsAndAdditiveProductCompatibilityFields() {
        Map<Class<?>, Set<String>> requiredFields = new LinkedHashMap<>();
        requiredFields.put(SalesOrderItemVO.class, Set.of(
            "id", "orderId", "itemId", "sku", "productName", "quantity", "unitPrice", "discount", "amount"));
        requiredFields.put(SalesOrderVO.class, Set.of(
            "id", "orderNo", "customerId", "customerName", "totalAmount", "orderDate", "deliveryDate",
            "status", "remark", "createdBy", "createdAt", "updatedAt", "items"));
        requiredFields.put(PurchaseOrderVO.class, Set.of(
            "id", "orderNo", "supplierId", "supplierName", "totalAmount", "orderDate", "expectedArrivalDate",
            "status", "remark", "createdBy", "createdAt", "updatedAt"));
        requiredFields.put(InventoryItemVO.class, Set.of(
            "id", "sku", "productName", "category", "specification", "unit", "unitCost", "quantity", "availableQuantity",
            "warningThreshold", "status", "createdAt", "updatedAt"));
        requiredFields.put(ProductionOrderVO.class, Set.of(
            "id", "orderNo", "productName", "plannedQuantity", "plannedStartDate", "plannedEndDate", "status",
            "remark", "createdBy", "createdAt", "updatedAt"));
        requiredFields.put(ReceivableVO.class, Set.of(
            "id", "billNo", "customerId", "customerName", "receivableAmount", "receivedAmount", "outstandingAmount",
            "dueDate", "status", "createdAt", "updatedAt"));
        requiredFields.put(ReceivableStatisticsVO.class, Set.of("total", "monthAdded", "received", "overdue"));
        requiredFields.put(CustomerVO.class, Set.of(
            "id", "customerCode", "customerName", "customerType", "contactName", "phone", "status", "address",
            "remark", "createdAt", "updatedAt"));
        requiredFields.put(SupplierVO.class, Set.of(
            "id", "supplierCode", "supplierName", "supplierType", "contactName", "phone", "status", "address",
            "remark", "createdAt", "updatedAt"));
        requiredFields.put(SysUserVO.class, Set.of(
            "id", "username", "realName", "phone", "departmentId", "departmentName", "roleId", "roleCode",
            "roleName", "status", "lastLoginAt", "roles", "permissions", "createdAt", "updatedAt"));

        requiredFields.forEach((voType, required) -> {
            Set<String> actual = Arrays.stream(voType.getRecordComponents())
                .map(RecordComponent::getName)
                .collect(java.util.stream.Collectors.toSet());
            assertThat(actual).as(voType.getSimpleName()).containsAll(required);
        });

        Set<String> additiveCompatibilityFields = Set.of(
            "itemType", "modelCode", "seriesName", "material", "color", "imageUrl", "rowVersion");
        assertThat(Arrays.stream(InventoryItemVO.class.getRecordComponents())
            .map(RecordComponent::getName)
            .collect(java.util.stream.Collectors.toSet()))
            .containsAll(additiveCompatibilityFields)
            .containsAll(requiredFields.get(InventoryItemVO.class));
        assertThat(Arrays.stream(SalesOrderItemVO.class.getRecordComponents())
            .map(RecordComponent::getName)
            .collect(java.util.stream.Collectors.toSet()))
            .containsAll(Set.of("modelCode", "seriesName", "material", "color", "specification", "imageUrl"))
            .containsAll(requiredFields.get(SalesOrderItemVO.class));

        assertThat(Arrays.stream(SysUserVO.class.getDeclaredFields())
            .map(java.lang.reflect.Field::getName))
            .doesNotContain("passwordHash");
    }

    @Test
    void businessControllersDoNotExposePersistenceEntitiesOrRawMaps() {
        List<Class<?>> controllers = List.of(
            SalesOrderController.class,
            PurchaseOrderController.class,
            InventoryController.class,
            ProductionOrderController.class,
            ReceivableController.class,
            CustomerController.class,
            SupplierController.class,
            SysUserController.class
        );

        assertThat(controllers.stream()
            .flatMap(controller -> List.of(controller.getDeclaredMethods()).stream())
            .map(Method::getGenericReturnType)
            .map(Object::toString)
            .filter(type -> type.contains(".entity.") || type.contains("java.util.Map")))
            .isEmpty();
    }

    @Test
    void userProjectionHandlesNullDepartmentAndDeterministicActiveRolesWithoutDuplicates() throws Exception {
        jdbc.update("INSERT INTO sys_role(id,role_code,role_name,status,created_at,updated_at) VALUES(3,'ACTIVE_A','活跃角色A','ACTIVE',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)");
        jdbc.update("INSERT INTO sys_role(id,role_code,role_name,status,created_at,updated_at) VALUES(4,'ACTIVE_B','活跃角色B','ACTIVE',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)");
        jdbc.update("INSERT INTO sys_role(id,role_code,role_name,status,created_at,updated_at) VALUES(5,'INACTIVE_X','停用角色X','DISABLED',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)");
        jdbc.update("INSERT INTO sys_user(id,username,real_name,phone,password_hash,dept_id,status,last_login_at,created_at,updated_at) VALUES(3,'multi_role','多角色用户','13600000003','hash',NULL,'ACTIVE',NULL,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)");
        jdbc.update("INSERT INTO sys_user_role(user_id,role_id) VALUES(3,5),(3,4),(3,3)");
        jdbc.update("INSERT INTO sys_role_permission(role_id,permission_id) VALUES(3,1),(4,2),(5,22)");

        assertThat(sysUserMapper.findActiveRoles(List.of(1L, 3L)))
            .extracting(SysUserMapper.UserRoleProjection::userId, SysUserMapper.UserRoleProjection::roleCode)
            .containsExactly(
                org.assertj.core.groups.Tuple.tuple(1L, "SUPER_ADMIN"),
                org.assertj.core.groups.Tuple.tuple(3L, "ACTIVE_A"),
                org.assertj.core.groups.Tuple.tuple(3L, "ACTIVE_B")
            );
        assertThat(sysUserMapper.findActivePermissions(List.of(3L)))
            .extracting(SysUserMapper.UserPermissionProjection::permissionCode)
            .containsExactly("sales:order:create", "sales:order:list");

        String authorization = "Bearer " + token();
        mockMvc.perform(get("/api/system/users?page=1&pageSize=10").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.total").value(3))
            .andExpect(jsonPath("$.data.records.length()").value(3))
            .andExpect(jsonPath("$.data.records[2].id").value(3))
            .andExpect(jsonPath("$.data.records[2].departmentName").doesNotExist())
            .andExpect(jsonPath("$.data.records[2].roleId").value(3))
            .andExpect(jsonPath("$.data.records[2].roleCode").value("ACTIVE_A"))
            .andExpect(jsonPath("$.data.records[2].roleName").value("活跃角色A"))
            .andExpect(jsonPath("$.data.records[2].roles.length()").value(2))
            .andExpect(jsonPath("$.data.records[2].roles[0]").value("ACTIVE_A"))
            .andExpect(jsonPath("$.data.records[2].roles[1]").value("ACTIVE_B"))
            .andExpect(jsonPath("$.data.records[2].permissions.length()").value(2))
            .andExpect(jsonPath("$.data.records[2].permissions[0]").value("sales:order:create"))
            .andExpect(jsonPath("$.data.records[2].permissions[1]").value("sales:order:list"));

        mockMvc.perform(get("/api/system/users/3").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.departmentName").doesNotExist())
            .andExpect(jsonPath("$.data.roleId").value(3))
            .andExpect(jsonPath("$.data.roleCode").value("ACTIVE_A"))
            .andExpect(jsonPath("$.data.roleName").value("活跃角色A"));
    }

    @Test
    void userDetailTreatsDanglingDepartmentAsMissing() throws Exception {
        jdbc.execute("SET REFERENTIAL_INTEGRITY FALSE");
        try {
            jdbc.update("INSERT INTO sys_user(id,username,real_name,phone,password_hash,dept_id,status,last_login_at,created_at,updated_at) VALUES(3,'dangling_dept','悬空部门用户','13600000004','hash',999,'ACTIVE',NULL,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)");

            mockMvc.perform(get("/api/system/users/3").header("Authorization", "Bearer " + token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.departmentId").value(999))
                .andExpect(jsonPath("$.data.departmentName").doesNotExist())
                .andExpect(jsonPath("$.data.roleId").doesNotExist())
                .andExpect(jsonPath("$.data.roleCode").doesNotExist())
                .andExpect(jsonPath("$.data.roleName").doesNotExist())
                .andExpect(jsonPath("$.data.roles.length()").value(0))
                .andExpect(jsonPath("$.data.permissions.length()").value(0));
        } finally {
            jdbc.update("DELETE FROM sys_user WHERE id=3");
            jdbc.execute("SET REFERENTIAL_INTEGRITY TRUE");
        }
    }

    private String token() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"admin\",\"password\":\"123456\"}"))
            .andExpect(status().isOk())
            .andReturn();
        return new com.fasterxml.jackson.databind.ObjectMapper()
            .readTree(result.getResponse().getContentAsString())
            .path("data")
            .path("token")
            .asText();
    }

    private record Source(Long id, String name) {}

    private record Target(Long id) {}
}
