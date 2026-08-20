### Task 3: 将业务 Controller 的 Entity 响应改为 VO

**Files:**
- Create: `erp-server/src/main/java/com/example/erp/sales/vo/SalesOrderItemVO.java`
- Create: `erp-server/src/main/java/com/example/erp/sales/vo/SalesOrderVO.java`
- Create: `erp-server/src/main/java/com/example/erp/purchase/vo/PurchaseOrderVO.java`
- Create: `erp-server/src/main/java/com/example/erp/inventory/vo/InventoryItemVO.java`
- Create: `erp-server/src/main/java/com/example/erp/production/vo/ProductionOrderVO.java`
- Create: `erp-server/src/main/java/com/example/erp/finance/vo/ReceivableVO.java`
- Create: `erp-server/src/main/java/com/example/erp/finance/vo/ReceivableStatisticsVO.java`
- Create: `erp-server/src/main/java/com/example/erp/customer/vo/CustomerVO.java`
- Create: `erp-server/src/main/java/com/example/erp/supplier/vo/SupplierVO.java`
- Create: `erp-server/src/main/java/com/example/erp/system/vo/SysUserVO.java`
- Create: `erp-server/src/main/java/com/example/erp/sales/vo/SalesOrderVOAssembler.java`
- Create: `erp-server/src/main/java/com/example/erp/purchase/vo/PurchaseOrderVOAssembler.java`
- Create: `erp-server/src/main/java/com/example/erp/inventory/vo/InventoryItemVOAssembler.java`
- Create: `erp-server/src/main/java/com/example/erp/production/vo/ProductionOrderVOAssembler.java`
- Create: `erp-server/src/main/java/com/example/erp/finance/vo/ReceivableVOAssembler.java`
- Create: `erp-server/src/main/java/com/example/erp/customer/vo/CustomerVOAssembler.java`
- Create: `erp-server/src/main/java/com/example/erp/supplier/vo/SupplierVOAssembler.java`
- Create: `erp-server/src/main/java/com/example/erp/system/vo/SysUserVOAssembler.java`
- Modify: `erp-server/src/main/java/com/example/erp/sales/controller/SalesOrderController.java`
- Modify: `erp-server/src/main/java/com/example/erp/sales/service/SalesOrderService.java`
- Modify: `erp-server/src/main/java/com/example/erp/sales/service/impl/SalesOrderServiceImpl.java`
- Modify: `erp-server/src/main/java/com/example/erp/purchase/controller/PurchaseOrderController.java`
- Modify: `erp-server/src/main/java/com/example/erp/purchase/service/PurchaseOrderService.java`
- Modify: `erp-server/src/main/java/com/example/erp/purchase/service/impl/PurchaseOrderServiceImpl.java`
- Modify: `erp-server/src/main/java/com/example/erp/inventory/controller/InventoryController.java`
- Modify: `erp-server/src/main/java/com/example/erp/inventory/service/InventoryService.java`
- Modify: `erp-server/src/main/java/com/example/erp/inventory/service/impl/InventoryServiceImpl.java`
- Modify: `erp-server/src/main/java/com/example/erp/production/controller/ProductionOrderController.java`
- Modify: `erp-server/src/main/java/com/example/erp/inventory/controller/InventoryController.java`
- Modify: `erp-server/src/main/java/com/example/erp/production/service/ProductionOrderService.java`
- Modify: `erp-server/src/main/java/com/example/erp/production/service/impl/ProductionOrderServiceImpl.java`
- Modify: `erp-server/src/main/java/com/example/erp/finance/controller/ReceivableController.java`
- Modify: `erp-server/src/main/java/com/example/erp/finance/service/ReceivableService.java`
- Modify: `erp-server/src/main/java/com/example/erp/finance/service/impl/ReceivableServiceImpl.java`
- Modify: `erp-server/src/main/java/com/example/erp/customer/controller/CustomerController.java`
- Modify: `erp-server/src/main/java/com/example/erp/customer/service/CustomerService.java`
- Modify: `erp-server/src/main/java/com/example/erp/customer/service/impl/CustomerServiceImpl.java`
- Modify: `erp-server/src/main/java/com/example/erp/supplier/controller/SupplierController.java`
- Modify: `erp-server/src/main/java/com/example/erp/supplier/service/SupplierService.java`
- Modify: `erp-server/src/main/java/com/example/erp/supplier/service/impl/SupplierServiceImpl.java`
- Modify: `erp-server/src/main/java/com/example/erp/system/controller/SysUserController.java`
- Modify: `erp-server/src/main/java/com/example/erp/system/service/SysUserService.java`
- Modify: `erp-server/src/main/java/com/example/erp/system/service/impl/SysUserServiceImpl.java`
- Modify: `erp-server/src/main/java/com/example/erp/sales/mapper/SalesOrderItemMapper.java`
- Modify: `erp-server/src/main/java/com/example/erp/export/ExcelExportService.java`
- Extend: `erp-server/src/test/java/com/example/erp/contract/ResponseExposureIntegrationTest.java`

**Interfaces:**

- `SalesOrderVO` 包含 `customerId`、`customerName`、`items`；`SalesOrderItemVO` 同时包含 `itemId`、`productName`、`sku`，查看模式不得只显示 ID。
- `PurchaseOrderVO` 包含 `supplierId`、`supplierName`。
- `ReceivableVO` 包含 `customerId`、`customerName`。
- `SysUserVO` 包含 `departmentId`、`departmentName`、`roleCode`、`roleName`、`roles`、`permissions`，绝不包含 `passwordHash`。
- 所有分页接口返回 `PageResult<VO>`；创建、更新、状态动作返回对应 VO。

**Complete VO field contract:**

| VO | Java fields |
|---|---|
| `SalesOrderItemVO` | `Long id, Long orderId, Long itemId, String sku, String productName, Integer quantity, BigDecimal unitPrice, BigDecimal discount, BigDecimal amount` |
| `SalesOrderVO` | `Long id, String orderNo, Long customerId, String customerName, BigDecimal totalAmount, LocalDate orderDate, LocalDate deliveryDate, String status, String remark, Long createdBy, LocalDateTime createdAt, LocalDateTime updatedAt, List<SalesOrderItemVO> items` |
| `PurchaseOrderVO` | `Long id, String orderNo, Long supplierId, String supplierName, BigDecimal totalAmount, LocalDate orderDate, LocalDate expectedArrivalDate, String status, String remark, Long createdBy, LocalDateTime createdAt, LocalDateTime updatedAt` |
| `InventoryItemVO` | `Long id, String sku, String productName, String category, String specification, String unit, Integer quantity, Integer availableQuantity, Integer warningThreshold, String status, LocalDateTime createdAt, LocalDateTime updatedAt` |
| `ProductionOrderVO` | `Long id, String orderNo, String productName, Integer plannedQuantity, LocalDate plannedStartDate, LocalDate plannedEndDate, String status, String remark, Long createdBy, LocalDateTime createdAt, LocalDateTime updatedAt` |
| `ReceivableVO` | `Long id, String billNo, Long customerId, String customerName, BigDecimal receivableAmount, BigDecimal receivedAmount, BigDecimal outstandingAmount, LocalDate dueDate, String status, LocalDateTime createdAt, LocalDateTime updatedAt` |
| `ReceivableStatisticsVO` | `BigDecimal total, BigDecimal monthAdded, BigDecimal received, BigDecimal overdue` |
| `CustomerVO` | `Long id, String customerCode, String customerName, String customerType, String contactName, String phone, String status, String address, String remark, LocalDateTime createdAt, LocalDateTime updatedAt` |
| `SupplierVO` | `Long id, String supplierCode, String supplierName, String supplierType, String contactName, String phone, String status, String address, String remark, LocalDateTime createdAt, LocalDateTime updatedAt` |
| `SysUserVO` | `Long id, String username, String realName, String phone, Long departmentId, String departmentName, Long roleId, String roleCode, String roleName, String status, LocalDateTime lastLoginAt, List<String> roles, List<String> permissions, LocalDateTime createdAt, LocalDateTime updatedAt` |

`remark`、`createdBy`、`lastLoginAt` 和数据库允许为空的文本可输出 null；其余必填字段不得无故缺失。`erp-web/src/types/domain.ts` 使用相同 camelCase 字段，`BigDecimal/Integer/Long -> number`、`LocalDate/LocalDateTime -> string`、nullable Java 字段 -> `T | null`。

- [ ] **Step 1: 写敏感字段和标签失败测试**

```java
mockMvc.perform(get("/api/system/users").header("Authorization", adminToken))
    .andExpect(jsonPath("$.data.records[0].passwordHash").doesNotExist())
    .andExpect(jsonPath("$.data.records[0].departmentName").isNotEmpty())
    .andExpect(jsonPath("$.data.records[0].roleCode").isNotEmpty());
```

销售、采购、应收详情分别断言 `customerName`、`supplierName`、`productName` 存在。

- [ ] **Step 2: 运行失败测试**

```powershell
cd erp-server
mvn -Dtest=ResponseExposureIntegrationTest test
```

Expected: FAIL，当前多个接口返回 Entity，销售明细没有商品标签，用户暴露面依赖手动清空字段。

- [ ] **Step 3: 为每个领域创建显式 assembler**

八个显式 Assembler 接收 Entity 或 mapper projection，返回 immutable record；不得把 Entity 直接交给 Controller，不得依赖 Jackson 忽略密码作为唯一保护。`SalesOrderItemMapper` 增加按 orderId 关联 `inventory_item` 的投影查询，填充 `productName` 和 `sku`。

- [ ] **Step 4: 修改 Service 和 Controller 返回类型**

按领域逐个修改并在每个领域后运行编译。`ExcelExportService` 改为消费 VO 列表，字段名保持现有工作簿列定义兼容。

- [ ] **Step 5: 扫描原始 Entity 返回**

```powershell
Select-String -Path erp-server/src/main/java/com/example/erp/*/controller/*.java -Pattern 'Result<.*Entity|Result<PageResult<(SalesOrder|PurchaseOrder|InventoryItem|ProductionOrder|Receivable|Customer|Supplier|SysUser)>'
```

Expected: 无匹配。

- [ ] **Step 6: 验证全领域响应**

```powershell
cd erp-server
mvn -Dtest=ResponseExposureIntegrationTest test
mvn test
```

Expected: PASS；所有 Controller 不再返回 persistence Entity 或原始 Map。

---

## Phase 2: 动态字典、标签与前端状态一致性


