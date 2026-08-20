### Task 4: 实现动态 Lookup API

**Files:**
- Create: `erp-server/src/main/java/com/example/erp/lookup/controller/LookupController.java`
- Create: `erp-server/src/main/java/com/example/erp/lookup/service/LookupService.java`
- Create: `erp-server/src/main/java/com/example/erp/lookup/service/impl/LookupServiceImpl.java`
- Create: `erp-server/src/main/java/com/example/erp/lookup/vo/ProductLookupVO.java`
- Create: `erp-server/src/main/java/com/example/erp/common/validation/ActiveStatus.java`
- Modify: `erp-server/src/main/java/com/example/erp/common/PageQuery.java`
- Modify: `erp-server/src/main/java/com/example/erp/system/dto/SysUserRequest.java`
- Modify: `erp-server/src/main/java/com/example/erp/system/service/impl/SysUserServiceImpl.java`
- Create: `erp-server/src/test/java/com/example/erp/lookup/LookupControllerIntegrationTest.java`

**Endpoints:**

```text
GET /api/lookups/customers?keyword=
GET /api/lookups/suppliers?keyword=
GET /api/lookups/products?keyword=
GET /api/lookups/roles?keyword=
GET /api/lookups/departments?keyword=
GET /api/lookups/categories?keyword=
GET /api/lookups/salespersons?keyword=
```

**Responses:**

```java
public record ProductLookupVO(
    Long value,
    String label,
    String code,
    BigDecimal unitCost,
    int availableQuantity,
    String category,
    boolean disabled
) {}
```

- customers/suppliers 只返回 `ACTIVE`。
- roles 只返回 `ACTIVE`，必须包含 `REPORT_VIEWER`。
- departments 返回 `sys_department` 当前数据。
- categories 返回 `inventory_item.category` 去重、去空、升序值。
- salespersons 返回 `ACTIVE` 用户，以 `realName` 为 label、用户 ID 为 value。
- products 返回库存商品的 SKU、名称、`unitCost`、可用库存和分类；当前 schema 没有权威销售价字段，销售单价继续由用户输入，不得把成本价自动当作销售价，也不得继续使用前端固定 680/1200 等价格。
- `SysUserRequest` 改为接收 `Long departmentId`、`Long roleId`，Service 按 ID 校验部门存在、角色为 ACTIVE；不再依赖可能重名或改名的部门/角色文本。
- `PageQuery` 增加 `Long salespersonId`；报表优先按用户 ID 过滤，并保留原 `salesperson` 名称参数作为旧客户端兼容路径。
- `PageQuery` 同时增加 `Long customerId`；报表从客户建议项选择后按 ID 精确过滤，并保留 `customer/customerName` 名称参数作为旧客户端兼容路径。

**Endpoint permission matrix:**

| Endpoint | Response | `@PreAuthorize` |
|---|---|---|
| `/api/lookups/customers` | `Result<List<LookupOptionVO>>` | `hasAnyAuthority('sales:order:list','reports:sales:view')` |
| `/api/lookups/suppliers` | `Result<List<LookupOptionVO>>` | `hasAuthority('purchase:order:list')` |
| `/api/lookups/products` | `Result<List<ProductLookupVO>>` | `hasAnyAuthority('sales:order:list','inventory:item:list','production:order:list')` |
| `/api/lookups/roles` | `Result<List<LookupOptionVO>>` | `hasAuthority('system:user:list')` |
| `/api/lookups/departments` | `Result<List<LookupOptionVO>>` | `hasAuthority('system:user:list')` |
| `/api/lookups/categories` | `Result<List<DictionaryOptionVO>>` | `hasAnyAuthority('inventory:item:list','reports:sales:view')` |
| `/api/lookups/salespersons` | `Result<List<LookupOptionVO>>` | `hasAuthority('reports:sales:view')` |

- [ ] **Step 1: 写动态数据失败测试**

测试在事务内插入一个启用客户、一个禁用客户、`REPORT_VIEWER` 角色和新分类，随后请求接口：启用项出现，禁用项不出现，新分类出现，角色代码完整。

- [ ] **Step 2: 写鉴权失败测试**

未登录请求必须返回 401；只有销售报表权限的用户可以读取客户、分类、销售人员报表筛选项，但不能读取用户管理专属角色/部门接口。

- [ ] **Step 3: 运行失败测试**

```powershell
cd erp-server
mvn -Dtest=LookupControllerIntegrationTest test
```

Expected: FAIL，`/api/lookups/*` 尚不存在。

- [ ] **Step 4: 实现参数绑定查询**

所有 keyword 使用 JDBC 参数或 MyBatis 参数绑定；上限固定 100，精确匹配项优先，再按 code/name 排序。不得拼接用户输入到 SQL。集成测试分别使用销售、采购、报表和系统用户管理权限账号验证矩阵中的允许与拒绝结果。

- [ ] **Step 5: 实现端点级权限**

Controller 使用明确的 `@PreAuthorize`；角色和部门要求 `system:user:list`，其余按消费模块列出权限，不以 `permitAll` 处理。

- [ ] **Step 6: 验证 Lookup API**

```powershell
cd erp-server
mvn -Dtest=LookupControllerIntegrationTest test
```

Expected: PASS；新增启用主数据无需重新构建前端即可通过 API 获取。

