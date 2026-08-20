# 东兴家具 ERP 产品与 BOM 基础实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在现有东兴家具 ERP 上建立真实的家具产品主数据、物料分类和版本化 BOM，为后续“销售订单 -> 生产任务 -> 领料 -> 完工入库”业务闭环提供稳定数据基础。

**Architecture:** 保留 `inventory_item` 作为成品与物料的统一主数据表，通过新增家具属性和 `item_type` 区分成品、板材、五金、面料及包装辅料；新增 `furniture_bom` 与 `furniture_bom_item` 管理 BOM 版本。后端使用独立 BOM 领域包，前端使用专用产品目录与 BOM 编辑页面，不把嵌套明细强行塞入通用 `BusinessTablePage`。

**执行状态（2026-08-19）：** Task 1-9 的代码侧交付已经实现并完成回归验证；清单中的步骤保留为原始实施顺序，不代表当前未开发。V3 migration 仍仅为已验证文件，未在持久数据库执行，既有 `inventory_item.item_type` 映射和数据库执行仍需单独审批。

**Tech Stack:** Java 17、Spring Boot 3.5、MyBatis-Plus、MySQL 8、Flyway、Vue 3、TypeScript、Element Plus、Vitest、Playwright、JUnit 5、MockMvc、Testcontainers。

## Global Constraints

- 本计划只实现产品主数据和 BOM，不自动生成生产单、采购单或领料单。
- 不执行任何数据库 migration、DDL、初始化脚本或 Compose 操作，除非用户单独确认目标数据库、备份、回滚与验证方案。
- `inventory_item.id` 继续作为销售订单明细、库存交易和 BOM 物料引用的统一物品 ID。
- 金额使用 `DECIMAL(18,2)`；BOM 用量使用 `DECIMAL(18,4)`；损耗率使用百分比 `DECIMAL(8,4)`。
- BOM 状态固定为 `DRAFT`、`ACTIVE`、`ARCHIVED`；同一成品任一时刻只能有一个有效 BOM。
- 后端 API 使用真实字段和值；前端不得继续把演示材质、颜色或尺寸描述成真实数据。
- 不增加新的前端 UI 框架，不改变现有 JWT、RBAC、统一响应体和异常处理方式。
- Mock Adapter 与 real adapter 必须保持相同字段、校验、状态行为和错误语义。
- 所有写操作需要权限校验、事务、审计目标 ID 和并发冲突保护。
- 桌面视口使用 `1600x900`，移动视口使用 `390x844` 完成视觉和交互验收。

## Scope

### 本期交付

1. 成品与物料统一主数据模型。
2. 家具系列、型号、材质、颜色、规格、图片地址和物品类型字段。
3. BOM 草稿、编辑、启用、归档与版本历史。
4. BOM 物料用量、单位、损耗率和排序。
5. 产品目录与 BOM 管理前端页面。
6. 家具销售订单仅可选择启用的成品家具。
7. 订单详情优先显示真实产品属性，缺失时明确显示“未维护”。

### 本期不交付

- 定制报价公式和套件选配。
- 自动拆单、自动排产和产能计算。
- BOM 展开生成采购计划。
- 生产领料、退料、工序报工和质检。
- 完工自动入库、销售发货自动出库。
- 多仓库、批次、条码和移动扫码。

## Target Data Model

```sql
ALTER TABLE inventory_item
  ADD COLUMN item_type VARCHAR(30) NOT NULL DEFAULT 'OTHER_MATERIAL' AFTER product_name,
  ADD COLUMN model_code VARCHAR(100) NULL AFTER category,
  ADD COLUMN series_name VARCHAR(100) NULL AFTER model_code,
  ADD COLUMN material VARCHAR(200) NULL AFTER series_name,
  ADD COLUMN color VARCHAR(100) NULL AFTER material,
  ADD COLUMN image_url VARCHAR(500) NULL AFTER color,
  ADD COLUMN row_version INT NOT NULL DEFAULT 0 AFTER image_url,
  ADD INDEX idx_inventory_item_type (item_type),
  ADD INDEX idx_inventory_series (series_name);

CREATE TABLE furniture_bom (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  finished_item_id BIGINT NOT NULL,
  version_no VARCHAR(30) NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
  effective_date DATE NULL,
  remark VARCHAR(500) NULL,
  row_version INT NOT NULL DEFAULT 0,
  created_by BIGINT NULL,
  created_at DATETIME NOT NULL,
  updated_at DATETIME NOT NULL,
  UNIQUE KEY uk_bom_finished_version (finished_item_id, version_no),
  INDEX idx_bom_finished_status (finished_item_id, status),
  CONSTRAINT fk_bom_finished_item FOREIGN KEY (finished_item_id) REFERENCES inventory_item(id)
);

CREATE TABLE furniture_bom_item (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  bom_id BIGINT NOT NULL,
  material_item_id BIGINT NOT NULL,
  quantity DECIMAL(18,4) NOT NULL,
  loss_rate DECIMAL(8,4) NOT NULL DEFAULT 0,
  unit VARCHAR(20) NOT NULL,
  sequence_no INT NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL,
  updated_at DATETIME NOT NULL,
  UNIQUE KEY uk_bom_material (bom_id, material_item_id),
  INDEX idx_bom_item_material (material_item_id),
  CONSTRAINT fk_bom_item_bom FOREIGN KEY (bom_id) REFERENCES furniture_bom(id) ON DELETE CASCADE,
  CONSTRAINT fk_bom_item_material FOREIGN KEY (material_item_id) REFERENCES inventory_item(id)
);
```

`item_type` 允许值：

```text
FINISHED_GOOD  成品家具
BOARD          板材与木料
HARDWARE       五金配件
FABRIC         面料与软装
PAINT          油漆与涂料
PACKAGING      包装辅料
OTHER_MATERIAL 其他生产物料
```

---

### Task 1: 固化数据库变更与迁移门禁

**Files:**
- Create: `erp-server/src/main/resources/db/migration/V3__furniture_product_and_bom.sql`
- Modify: `erp-server/src/test/resources/schema-test.sql`
- Modify: `erp-server/src/test/resources/data-test.sql`
- Modify: `sql/schema.sql`
- Modify: `sql/data.sql`
- Test: `erp-server/src/test/java/com/example/erp/migration/FurnitureBomSchemaTest.java`

**Interfaces:**
- Produces: `inventory_item.item_type` 和家具属性列。
- Produces: `furniture_bom`、`furniture_bom_item` 表及约束。
- Consumed by: Tasks 2-8。

- [ ] **Step 1: 编写 H2 schema 回归测试**

测试通过 `JdbcTemplate` 查询 `INFORMATION_SCHEMA.COLUMNS` 和表约束，断言新增字段、唯一键及外键存在；插入重复 `(finished_item_id, version_no)` 时必须失败。

- [ ] **Step 2: 运行测试并确认失败**

```powershell
cd erp-server
mvn -Dtest=FurnitureBomSchemaTest test
```

预期：因 `item_type` 或 `furniture_bom` 不存在而失败。

- [ ] **Step 3: 创建 V3 migration 草案**

使用本计划 `Target Data Model` 中的 SQL；migration 只能创建，不得在当前持久数据库执行。

- [ ] **Step 4: 同步测试 schema 和新库初始化脚本**

`schema-test.sql` 使用 H2 兼容语法；`sql/schema.sql` 与 V3 的最终表结构一致。`data-test.sql` 和 `sql/data.sql` 为现有库存记录补齐明确的 `item_type`，成品家具不得依赖默认值。

- [ ] **Step 5: 运行 schema 测试**

```powershell
cd erp-server
mvn -Dtest=FurnitureBomSchemaTest test
```

预期：PASS，且没有连接外部 MySQL。

- [ ] **Step 6: 输出 migration 执行前审批清单**

清单必须包含目标数据库 URL 脱敏值、备份位置、预计锁表影响、回滚 SQL、校验查询和维护窗口；未获确认时停留在“文件已准备”状态。

### Task 2: 扩展统一产品与物料主数据后端契约

**Files:**
- Modify: `erp-server/src/main/java/com/example/erp/inventory/entity/InventoryItem.java`
- Create: `erp-server/src/main/java/com/example/erp/inventory/dto/InventoryItemRequest.java`
- Modify: `erp-server/src/main/java/com/example/erp/inventory/vo/InventoryItemVO.java`
- Modify: `erp-server/src/main/java/com/example/erp/inventory/vo/InventoryItemVOAssembler.java`
- Modify: `erp-server/src/main/java/com/example/erp/inventory/service/InventoryService.java`
- Modify: `erp-server/src/main/java/com/example/erp/inventory/service/impl/InventoryServiceImpl.java`
- Modify: `erp-server/src/main/java/com/example/erp/inventory/controller/InventoryController.java`
- Modify: `erp-server/src/main/java/com/example/erp/common/PageQuery.java`
- Test: `erp-server/src/test/java/com/example/erp/inventory/InventoryItemIntegrationTest.java`

**Interfaces:**
- Produces: `POST /api/inventory/items`。
- Produces: `PUT /api/inventory/items/{id}`。
- Produces: `GET /api/inventory/items?itemType=FINISHED_GOOD`。
- Produces: `InventoryItemVO` 新字段 `itemType`、`modelCode`、`seriesName`、`material`、`color`、`imageUrl`、`unitCost`、`rowVersion`。

- [ ] **Step 1: 编写创建、更新、筛选和重复 SKU 的集成测试**

请求示例：

```json
{
  "sku": "FG-SOFA-001",
  "productName": "云栖布艺沙发",
  "itemType": "FINISHED_GOOD",
  "category": "客厅家具",
  "modelCode": "YQ-SF-01",
  "seriesName": "云栖系列",
  "material": "白蜡木 + 棉麻面料",
  "color": "烟灰蓝",
  "specification": "2180 x 920 x 860 mm",
  "unit": "套",
  "unitCost": 2680.00,
  "warningThreshold": 5,
  "imageUrl": "/assets/products/yq-sf-01.png"
}
```

断言无权限为 `403`、重复 SKU 为 `400`、未知 `itemType` 为 `400`、负成本或负预警值为 `400`；两个客户端使用同一 `rowVersion` 更新时，第二次更新必须返回并发冲突。

- [ ] **Step 2: 运行测试并确认失败**

```powershell
cd erp-server
mvn -Dtest=InventoryItemIntegrationTest test
```

- [ ] **Step 3: 定义请求 DTO 和枚举校验**

`InventoryItemRequest` 必填 `sku`、`productName`、`itemType`、`unit`；`unitCost >= 0`，`warningThreshold >= 0`。服务层使用允许列表校验 `itemType`，不要直接相信任意字符串。

- [ ] **Step 4: 实现事务化创建和更新**

新增记录初始化 `quantity=0`、`availableQuantity=0`、`rowVersion=0`，库存数量只能通过现有入库/出库接口改变。更新接口不得接受数量字段，防止绕过库存交易日志；更新条件必须包含 `id` 和 `rowVersion`，冲突时返回“产品资料已被其他用户修改，请刷新后重试”。

- [ ] **Step 5: 扩展列表查询**

`PageQuery` 新增 `itemType` 和 `seriesName`；查询保持分页，并为 `itemType` 使用等值条件、`seriesName` 使用模糊匹配。

- [ ] **Step 6: 运行后端相关测试**

```powershell
cd erp-server
mvn -Dtest=InventoryItemIntegrationTest,LookupControllerIntegrationTest test
```

### Task 3: 建立 BOM 后端领域与状态机

**Files:**
- Create: `erp-server/src/main/java/com/example/erp/bom/entity/FurnitureBom.java`
- Create: `erp-server/src/main/java/com/example/erp/bom/entity/FurnitureBomItem.java`
- Create: `erp-server/src/main/java/com/example/erp/bom/dto/FurnitureBomRequest.java`
- Create: `erp-server/src/main/java/com/example/erp/bom/vo/FurnitureBomVO.java`
- Create: `erp-server/src/main/java/com/example/erp/bom/mapper/FurnitureBomMapper.java`
- Create: `erp-server/src/main/java/com/example/erp/bom/mapper/FurnitureBomItemMapper.java`
- Create: `erp-server/src/main/java/com/example/erp/bom/service/FurnitureBomService.java`
- Create: `erp-server/src/main/java/com/example/erp/bom/service/impl/FurnitureBomServiceImpl.java`
- Create: `erp-server/src/main/java/com/example/erp/bom/controller/FurnitureBomController.java`
- Test: `erp-server/src/test/java/com/example/erp/bom/FurnitureBomIntegrationTest.java`

**Interfaces:**
- Produces: `GET /api/boms`、`GET /api/boms/{id}`。
- Produces: `POST /api/boms`、`PUT /api/boms/{id}`。
- Produces: `POST /api/boms/{id}/activate`、`POST /api/boms/{id}/archive`。
- Produces: `GET /api/boms/products/{finishedItemId}/active`。

- [ ] **Step 1: 编写 BOM 主路径集成测试**

覆盖创建草稿、编辑草稿、启用、查询当前有效版本、归档。启用新版本后，旧 `ACTIVE` 版本必须在同一事务中变为 `ARCHIVED`。

- [ ] **Step 2: 编写 BOM 边界测试**

覆盖以下拒绝行为：成品不是 `FINISHED_GOOD`、物料引用成品本身、重复物料、数量小于等于零、损耗率小于 0 或大于 100、编辑非草稿、并发版本不一致。

- [ ] **Step 3: 运行测试并确认失败**

```powershell
cd erp-server
mvn -Dtest=FurnitureBomIntegrationTest test
```

- [ ] **Step 4: 定义请求与响应结构**

```java
public record FurnitureBomRequest(
    Long finishedItemId,
    String versionNo,
    LocalDate effectiveDate,
    String remark,
    Integer rowVersion,
    List<Item> items
) {
    public record Item(
        Long materialItemId,
        BigDecimal quantity,
        BigDecimal lossRate,
        String unit,
        Integer sequenceNo
    ) {}
}
```

- [ ] **Step 5: 实现事务与并发控制**

创建/更新 BOM 头和明细必须在同一事务中完成。更新条件必须包含 `id`、`status=DRAFT` 和 `row_version`；更新数量为 0 时返回“BOM 已被其他用户修改，请刷新后重试”。

- [ ] **Step 6: 实现启用状态转换**

启用流程顺序：锁定目标 BOM -> 校验至少一条明细 -> 归档同成品其他 ACTIVE BOM -> 将目标改为 ACTIVE -> 提交。禁止直接从 ARCHIVED 回到 ACTIVE。

- [ ] **Step 7: 运行 BOM 测试**

```powershell
cd erp-server
mvn -Dtest=FurnitureBomIntegrationTest test
```

### Task 4: 新增权限、Lookup 与审计契约

**Files:**
- Modify: `sql/permission.sql`
- Modify: `erp-server/src/test/resources/data-test.sql`
- Modify: `erp-server/src/main/java/com/example/erp/lookup/service/impl/LookupServiceImpl.java`
- Modify: `erp-server/src/main/java/com/example/erp/audit/AuditTargetResolver.java`
- Test: `erp-server/src/test/java/com/example/erp/lookup/LookupControllerIntegrationTest.java`
- Test: `erp-server/src/test/java/com/example/erp/audit/AuditAndStatusIntegrationTest.java`

**Interfaces:**
- Produces permissions: `inventory:item:create`、`inventory:item:update`、`bom:list`、`bom:create`、`bom:update`、`bom:activate`。
- Produces lookup keys: `finished-products`、`production-materials`。

- [ ] **Step 1: 先写权限与 Lookup 失败测试**

普通报表用户访问 BOM 返回 `403`；生产主管可查询和编辑 BOM；销售产品下拉仅返回 `FINISHED_GOOD`；BOM 物料下拉排除 `FINISHED_GOOD` 和停用记录。

- [ ] **Step 2: 更新权限初始化数据**

管理员拥有全部新权限；生产主管拥有 BOM 权限；仓库主管拥有产品查看、创建和更新权限；销售经理只有成品 lookup 权限，不获得 BOM 写权限。

- [ ] **Step 3: 扩展 LookupController 白名单和服务实现**

返回结构继续使用 `LookupOptionVO`，`value` 为物品 ID，`label` 为产品名称，`code` 为 SKU；附加 `category`、`unitCost`、`availableQuantity` 和家具属性。

- [ ] **Step 4: 添加 BOM 写操作审计目标解析**

创建后写入 BOM ID；更新、启用和归档使用路径 ID。审计 detail 不记录完整 BOM 明细和潜在敏感备注。

- [ ] **Step 5: 运行权限、Lookup 与审计测试**

```powershell
cd erp-server
mvn -Dtest=LookupControllerIntegrationTest,AuditAndStatusIntegrationTest,FurnitureBomIntegrationTest test
```

### Task 5: 建立前端产品与 BOM API 契约

**Files:**
- Create: `erp-web/src/types/catalog.ts`
- Create: `erp-web/src/api/catalog.ts`
- Create: `erp-web/src/api/bom.ts`
- Modify: `erp-web/src/types/common.ts`
- Modify: `erp-web/src/api/lookups.ts`
- Modify: `erp-web/src/mock/seed.ts`
- Modify: `erp-web/src/mock/service.ts`
- Test: `erp-web/tests/catalog-api.test.ts`
- Test: `erp-web/tests/bom-api.test.ts`

**Interfaces:**
- Produces: `CatalogItem`、`FurnitureBom`、`FurnitureBomItem` TypeScript 类型。
- Produces: `catalogApi.list/create/update`。
- Produces: `bomApi.list/get/create/update/activate/archive`。

- [ ] **Step 1: 编写 Mock/real adapter 对等测试**

测试请求路径、分页参数、payload 字段和状态动作；Mock 返回结构必须与 real adapter 类型一致。

- [ ] **Step 2: 运行测试并确认失败**

```powershell
cd erp-web
npm test -- tests/catalog-api.test.ts tests/bom-api.test.ts
```

- [ ] **Step 3: 定义类型**

```ts
export type ItemType =
  | 'FINISHED_GOOD' | 'BOARD' | 'HARDWARE' | 'FABRIC'
  | 'PAINT' | 'PACKAGING' | 'OTHER_MATERIAL'

export interface FurnitureBomItem {
  id?: number
  materialItemId: number
  materialName?: string
  materialSku?: string
  quantity: number
  lossRate: number
  unit: string
  sequenceNo: number
}
```

- [ ] **Step 4: 实现独立 API 模块**

不要继续扩大通用 `apiAdapter` 的职责。`catalog.ts` 只处理产品/物料主数据；`bom.ts` 只处理 BOM 和状态动作。

- [ ] **Step 5: 扩展 Mock 数据和状态约束**

Mock 至少包含 4 个成品、6 类生产物料、每个成品 2 个 BOM 版本。Mock 必须拒绝编辑 ACTIVE/ARCHIVED BOM，并模拟版本冲突。

- [ ] **Step 6: 运行 API 契约测试**

```powershell
cd erp-web
npm test -- tests/catalog-api.test.ts tests/bom-api.test.ts
```

### Task 6: 实现产品与物料目录页面

**Files:**
- Create: `erp-web/src/views/catalog/index.vue`
- Create: `erp-web/src/components/catalog/CatalogEditorDrawer.vue`
- Create: `erp-web/src/components/catalog/ProductThumbnail.vue`
- Modify: `erp-web/src/router/index.ts`
- Modify: `erp-web/src/components/layout/AppSidebar.vue`
- Test: `erp-web/tests/catalog-page.test.ts`
- Test: `erp-web/e2e/catalog.spec.ts`

**Interfaces:**
- Consumes: `catalogApi`、`CatalogItem`。
- Produces route: `/catalog/items`，标题“家具产品与物料”。

- [ ] **Step 1: 编写列表筛选和权限测试**

覆盖物品类型、SKU、名称、系列和状态筛选；无创建权限时不渲染“新增”；库存数量只读。

- [ ] **Step 2: 编写表单校验测试**

成品家具必须填写型号、系列和规格；生产物料必须填写类别和单位；图片 URL 只允许项目内相对路径或 `https`，拒绝 `javascript:`、`data:` 和未知协议。

- [ ] **Step 3: 实现页面布局**

顶部使用紧凑筛选栏；主体使用数据表格；产品缩略图固定为 `48x36`，加载失败显示统一占位图。不要把产品列表做成营销卡片墙。

- [ ] **Step 4: 实现编辑抽屉**

使用分组字段“基础信息”“家具属性”“库存策略”；数量字段只读，并提示库存变化需通过入库/出库操作完成。

- [ ] **Step 5: 运行组件与 E2E 测试**

```powershell
cd erp-web
npm test -- tests/catalog-page.test.ts
npx playwright test e2e/catalog.spec.ts
```

### Task 7: 实现 BOM 列表与编辑器

**Files:**
- Create: `erp-web/src/views/bom/index.vue`
- Create: `erp-web/src/components/bom/BomEditorDrawer.vue`
- Create: `erp-web/src/components/bom/BomMaterialTable.vue`
- Create: `erp-web/src/components/bom/BomVersionHistory.vue`
- Modify: `erp-web/src/router/index.ts`
- Modify: `erp-web/src/components/layout/AppSidebar.vue`
- Test: `erp-web/tests/bom-editor.test.ts`
- Test: `erp-web/e2e/bom.spec.ts`

**Interfaces:**
- Consumes: `bomApi`、`finished-products` lookup、`production-materials` lookup。
- Produces route: `/production/boms`，标题“家具 BOM 管理”。

- [ ] **Step 1: 编写 BOM 编辑器行为测试**

覆盖新增/删除物料行、重复物料拦截、用量四位小数、损耗率范围、排序、保存草稿和只读 ACTIVE 版本。

- [ ] **Step 2: 编写版本冲突与状态动作测试**

保存返回 `409` 时保留用户输入并显示“BOM 已被其他用户修改”；启用前显示成品、版本号、明细数量和影响提示。

- [ ] **Step 3: 实现 BOM 列表**

列包括成品、版本号、状态、生效日期、物料项数、更新时间和操作。默认按成品和版本倒序；支持成品、状态和生效日期筛选。

- [ ] **Step 4: 实现 BOM 编辑抽屉**

抽屉宽度使用 `min(880px, 96vw)`；物料行具有稳定列宽，移动端转为逐行字段布局；总用量仅作辅助汇总，不把不同单位直接相加。

- [ ] **Step 5: 实现启用与归档确认**

启用按钮只对 DRAFT 可见；归档按钮只对 ACTIVE 可见；按钮禁用和 loading 状态覆盖整个请求周期，防止重复提交。

- [ ] **Step 6: 运行组件与 E2E 测试**

```powershell
cd erp-web
npm test -- tests/bom-editor.test.ts
npx playwright test e2e/bom.spec.ts
```

### Task 8: 将销售订单和详情接入真实家具属性

**Files:**
- Modify: `erp-server/src/main/java/com/example/erp/lookup/vo/ProductLookupVO.java`
- Modify: `erp-server/src/main/java/com/example/erp/sales/vo/SalesOrderItemVO.java`
- Modify: `erp-server/src/main/java/com/example/erp/sales/vo/SalesOrderVOAssembler.java`
- Modify: `erp-web/src/components/common/RecordDrawer.vue`
- Modify: `erp-web/src/utils/furniture.ts`
- Modify: `erp-web/src/composables/useLookupOptions.ts`
- Test: `erp-web/tests/record-drawer.test.ts`
- Test: `erp-server/src/test/java/com/example/erp/contract/ResponseExposureIntegrationTest.java`

**Interfaces:**
- Consumes: 成品 lookup 和真实产品属性。
- Produces: 销售订单明细中稳定的产品快照展示字段。

- [ ] **Step 1: 编写后端响应契约测试**

销售订单详情返回产品名称、SKU、型号、系列、材质、颜色、规格和图片地址；不得暴露 `unitCost` 给没有成本权限的销售详情接口。

- [ ] **Step 2: 编写前端真实属性优先测试**

有真实字段时完整展示；字段缺失时显示“未维护”；不再通过记录 ID 推导材质、颜色或规格。

- [ ] **Step 3: 限制销售产品 lookup**

销售订单只能选择启用的 `FINISHED_GOOD`。后端同时校验该约束，禁止直接构造请求把板材、五金或面料加入销售订单。

- [ ] **Step 4: 收敛演示映射工具**

`src/utils/furniture.ts` 只保留标签与占位图逻辑，删除基于数组和 ID 生成材质/颜色/尺寸的行为。

- [ ] **Step 5: 运行契约测试**

```powershell
cd erp-server
mvn -Dtest=ResponseExposureIntegrationTest,ErpApiIntegrationTest test

cd ../erp-web
npm test -- tests/record-drawer.test.ts
```

### Task 9: 全链路验证、文档和迁移审批准备

**Files:**
- Modify: `README.md`
- Create: `docs/audits/2026-08-17-product-bom-verification.md`
- Modify: `erp-web/e2e/real-adapter.spec.ts`
- Modify: `erp-web/e2e/compose-smoke.spec.ts`

**Interfaces:**
- Produces: 可复核的测试证据和 migration 执行包。

- [ ] **Step 1: 运行后端全量测试**

```powershell
cd erp-server
mvn test
```

预期：全部通过；普通测试不得连接持久 MySQL。

- [ ] **Step 2: 运行前端全量测试与构建**

```powershell
cd erp-web
npm test
npm run build
```

- [ ] **Step 3: 运行 Mock E2E**

```powershell
cd erp-web
npx playwright test e2e/erp.spec.ts e2e/catalog.spec.ts e2e/bom.spec.ts
```

- [ ] **Step 4: 运行隔离 real adapter E2E**

```powershell
cd erp-web
npm run test:e2e:real
```

预期：产品 CRUD、BOM 版本状态和销售成品限制均通过 H2 test profile。

- [ ] **Step 5: 完成视觉回归**

在 `1600x900` 和 `390x844` 检查产品目录、产品编辑抽屉、BOM 列表、BOM 编辑抽屉和销售订单详情；验证无横向页面溢出、操作列可达、图片失败占位稳定。

- [ ] **Step 6: 编写验证报告**

报告记录命令、退出码、测试数量、截图路径、未运行项目和残余风险。构建警告不得描述为通过项。

- [ ] **Step 7: 准备数据库执行审批包**

只准备以下材料，不执行：V3 SQL、备份命令、回滚 SQL、数据预览查询、影响行数预估、执行后验证查询和停机窗口建议。

## Acceptance Criteria

- 产品与物料能够按类型、SKU、名称、系列和状态查询。
- 库存数量只能通过库存操作改变，产品编辑不能直接覆盖数量。
- 成品家具能够创建多个 BOM 版本，但只能有一个 ACTIVE 版本。
- BOM 不能引用自身、重复物料或非法用量，编辑冲突不会静默覆盖。
- 销售订单只能选择成品家具，详情展示真实家具属性。
- Mock、H2 real adapter 和 TypeScript 契约保持一致。
- 新页面在桌面和移动端均可完成查询、创建、编辑和状态操作。
- 未经明确审批，V3 migration 未在任何持久数据库执行。

## Follow-on Roadmap

完成本计划后，再分别制定以下独立计划：

1. **Phase 2B：销售订单拆解与生产/采购建议**  
   根据 ACTIVE BOM 计算需求量和缺口，生成可人工确认的生产任务与采购建议，不直接自动写入业务单据。

2. **Phase 2C：生产领料与完工入库**  
   建立领料单、退料单、完工入库单和库存事务幂等键，处理并发库存扣减。

3. **Phase 2D：发货、回款与经营看板闭环**  
   将成品出库、销售交付、应收生成和回款状态接入真实业务链路，替换看板中的估算指标。

## Execution Notes

- 当前工作目录不是 Git 仓库，执行时无法依赖 `git diff`、分支或提交检查；若后续恢复 Git，应只暂存当前任务相关文件。
- 本计划包含 migration 文件编写，但不包含 migration 执行授权。
- 推荐按 Task 1-9 顺序执行；Task 6 与 Task 7 可在 Task 5 完成后并行，但必须由 Task 8 统一收敛销售订单契约。
