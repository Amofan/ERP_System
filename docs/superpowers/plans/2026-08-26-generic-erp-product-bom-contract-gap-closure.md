# 通用 ERP 产品/BOM 契约缺口修复 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 修复产品/BOM 完成计划审计发现的真实 MySQL 销售明细写入、H2 schema、Mock/真实校验语义、BOM 数值边界和 409 表单保留验证缺口。

**Architecture:** 以后端错误消息和持久 schema 为唯一业务契约来源；前端本地预校验与 Mock 实现等价规则，但真实 API 仍是最终裁决。销售明细复用已有 `BaseEntity` 审计字段填充机制，使 H2、Compose SQL 与 MySQL Flyway 后的 NOT NULL 结构一致；一次性 MySQL 容器只在 Docker 可用时验证，不触及持久开发库。

**Tech Stack:** Java 17, Spring Boot 3.5, Bean Validation, MyBatis-Plus, H2, MySQL 8.4 Testcontainers, Vue 3, TypeScript, Vitest, Playwright.

## 执行状态（2026-08-26）

- 本计划 Task 1 的实现与初始验证已完成。
- 本计划 Task 2-4 遗留的前端数值矩阵、Mock 业务错误、页面级 409 保留、后端完整错误文本与文档治理，已由 `docs/superpowers/plans/2026-08-26-product-bom-regression-and-plan-closure.md` 收口；精确命令结果见 `docs/audits/2026-08-26-generic-product-bom-gap-closure-verification.md`。
- 以下原始复选框保留为历史执行记录。此前“先写失败测试”的命令没有可复核的前态日志，不能只凭当前通过结果倒填。

## Global Constraints

- 保持 `/api/boms`、`bom:*`、`/catalog/items`、`/production/boms`、`product_bom` 和 `product_bom_item` 外部契约不变。
- 不执行持久 MySQL migration、DDL、DML、数据修复、部署、远程操作、Compose 卷删除或 `docker compose down -v`。
- 不新增依赖；复用 `BaseEntity`、`MybatisPlusConfig`、现有 Vitest/MockMvc/Testcontainers/Playwright 配置。
- 后端 `BusinessException` 的 HTTP 400/409 响应消息为 Mock 和前端预校验应遵循的文本；Mock 本身不模拟 HTTP transport。
- BOM 用量为正且最多 4 位小数；损耗率为 `[0, 100]` 且最多 4 位小数；`sequenceNo` 为非负整数。
- 图片只允许空值、以单个 `/` 开头的项目内相对路径，或无 userInfo 且带 host 的 HTTPS URL。
- 计划执行完成前不得把 2026-08-20 完成计划的全部勾选或验证报告改写为当前已完成事实。

---

## Files and Responsibilities

- Modify: `erp-server/src/main/java/com/example/erp/sales/entity/SalesOrderItem.java` - 将销售明细纳入已有创建/更新时间自动填充。
- Modify: `erp-server/src/test/resources/schema-test.sql` - 镜像 `sales_order_item` 的两个 NOT NULL 审计列。
- Modify: `erp-server/src/test/resources/data-test.sql` - 为订单明细种子显式提供两个时间值。
- Modify: `erp-server/src/test/java/com/example/erp/migration/ProductBomSchemaTest.java` - 断言订单明细审计列及非空约束。
- Modify: `erp-server/src/test/java/com/example/erp/ErpApiIntegrationTest.java` - 通过 API 创建/更新销售订单并断言明细时间已写入。
- Modify: `erp-server/src/test/java/com/example/erp/migration/FlywayMigrationMySqlTest.java` - 在一次性 MySQL 上走应用层或同等 Mapper 路径，证明审计字段可写入。
- Modify: `erp-server/src/main/java/com/example/erp/bom/dto/ProductBomRequest.java` - 为两个小数字段声明精度限制，并将排序号约束维持为整数。
- Modify: `erp-server/src/main/java/com/example/erp/bom/service/impl/ProductBomServiceImpl.java` - 固化 BOM 失败条件和错误文本，防御绕过 Bean Validation 的内部调用。
- Modify: `erp-server/src/main/java/com/example/erp/inventory/service/impl/InventoryServiceImpl.java` - 保持为图片 URL 契约的后端唯一实现，必要时只提取包内无状态校验器。
- Modify: `erp-web/src/mock/service.ts` - 等价实现图片 URL、BOM 错误字典、有限数值、四位精度和整数排序校验。
- Modify: `erp-web/src/components/catalog/CatalogEditorDrawer.vue` - 使用与 Mock 等价的图片预校验和后端消息。
- Modify: `erp-web/src/components/bom/BomEditorDrawer.vue` - 在提交前拒绝非有限、超过 4 位小数或非整数排序输入。
- Modify: `erp-web/tests/catalog-api.test.ts` - 覆盖 Mock 图片 URL 接受/拒绝矩阵。
- Modify: `erp-web/tests/bom-api.test.ts` - 覆盖 Mock stale `rowVersion`、错误字典和数值边界。
- Modify: `erp-web/tests/bom-disabled-material.test.ts` - 将停用物料预期收敛为后端标准消息。
- Modify: `erp-web/tests/bom-editor.test.ts` - 覆盖组件输入边界与 409 后抽屉/表单保留。
- Modify: `erp-server/src/test/java/com/example/erp/inventory/InventoryItemIntegrationTest.java` - 覆盖真实端图片 URL 矩阵和标准错误文本。
- Modify: `erp-server/src/test/java/com/example/erp/bom/ProductBomIntegrationTest.java` - 覆盖真实端 BOM 错误字典、`@Digits`、排序号和乐观锁。
- Modify: `erp-web/e2e/real-adapter.spec.ts` - 通过真实 API/界面覆盖一次 BOM 409 后编辑输入仍可见。
- Modify: `docs/audits/2026-08-20-generic-product-bom-plan-compliance-audit.md` 或新建 `docs/audits/2026-08-26-generic-product-bom-gap-closure-verification.md` - 记录补充计划完成时的新证据与 Docker 可用性结果。

## Canonical Test Vectors

| Case | Expected result |
|---|---|
| `''`, `'/product-placeholder.svg'`, `'/assets/a.png'`, `'https://cdn.example.com/a.png'` | accepted |
| `'//example.com/a.png'`, `'http://example.com/a.png'`, `'javascript:alert(1)'`, `'data:image/png;base64,AAAA'`, `'https://'`, `'https://user@example.com/a.png'` | rejected with `图片地址只允许项目内相对路径或 HTTPS` |
| `quantity=0`, `quantity=NaN`, `quantity=Infinity`, `quantity=1.00001` | rejected |
| `lossRate=-0.0001`, `lossRate=100.00001`, `lossRate=NaN`, `lossRate=1.00001` | rejected |
| `sequenceNo=-1`, `sequenceNo=1.5`, `sequenceNo=NaN`, `sequenceNo=Infinity` | rejected |
| missing material ID | `BOM 物料不存在` |
| disabled or `FINISHED_GOOD` material | `BOM 明细只能选择启用的生产物料` |
| inactive/DRAFT violation on edit | `仅草稿 BOM 可编辑` |
| stale BOM update | HTTP 409 / `BOM 已被其他用户修改，请刷新后重试`; drawer stays open and fields remain unchanged |

### Task 1: Restore Sales Item Audit-Field Persistence

**Files:**
- Modify: `erp-server/src/main/java/com/example/erp/sales/entity/SalesOrderItem.java:1-27`
- Modify: `erp-server/src/test/resources/schema-test.sql:16`
- Modify: `erp-server/src/test/resources/data-test.sql` sales-order-item INSERT
- Modify: `erp-server/src/test/java/com/example/erp/migration/ProductBomSchemaTest.java:19-35`
- Modify: `erp-server/src/test/java/com/example/erp/ErpApiIntegrationTest.java:391-430`

**Interfaces:**
- Consumes: `BaseEntity` exposes `id`, `createdAt`, `updatedAt`; `MybatisPlusConfig.metaObjectHandler()` fills those values on INSERT.
- Produces: Every `SalesOrderItemMapper.insert(SalesOrderItem)` includes non-null audit timestamps compatible with V2 and `sql/schema.sql`.

- [ ] **Step 1: Write H2 regression assertions before entity/schema changes**

Add assertions which require `SALES_ORDER_ITEM` to expose `CREATED_AT` and `UPDATED_AT`, require both `IS_NULLABLE = 'NO'`, and query the order created by `salesProductSnapshotsRemainStableAndLegacyRowsFallback` for non-null detail timestamps.

```java
assertThat(columnNames("SALES_ORDER_ITEM")).contains("CREATED_AT", "UPDATED_AT");
assertThat(nullable("SALES_ORDER_ITEM", "CREATED_AT")).isEqualTo("NO");
assertThat(nullable("SALES_ORDER_ITEM", "UPDATED_AT")).isEqualTo("NO");
assertThat(jdbc.queryForObject(
    "SELECT COUNT(*) FROM sales_order_item WHERE order_id=? AND created_at IS NOT NULL AND updated_at IS NOT NULL",
    Integer.class, orderId
)).isEqualTo(1);
```

- [ ] **Step 2: Run the focused H2 tests and confirm they fail on the missing schema columns**

Run:

```powershell
cd erp-server
mvn "-Dtest=ProductBomSchemaTest,ErpApiIntegrationTest" test
```

Expected: failure identifying missing `CREATED_AT`/`UPDATED_AT`, before modifying production code.

- [ ] **Step 3: Make the smallest persistence change**

Make `SalesOrderItem` extend the existing `BaseEntity`, matching `ProductBomItem`; preserve its table name and all current business/snapshot fields. Add `@EqualsAndHashCode(callSuper = true)` so Lombok includes inherited state. Do not hand-set timestamps in `SalesOrderServiceImpl` if the existing MyBatis fill mechanism supplies them.

```java
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sales_order_item")
public class SalesOrderItem extends BaseEntity {
    private Long orderId;
    // existing item, snapshot, quantity and amount fields unchanged
}
```

Change H2 schema definition to match `sql/schema.sql`:

```sql
CREATE TABLE sales_order_item(
  ...,
  amount DECIMAL(18,2),
  created_at TIMESTAMP NOT NULL,
  updated_at TIMESTAMP NOT NULL
);
```

Update every H2 seed/direct `sales_order_item` INSERT to name these columns and use the corresponding parent-order timestamps rather than relying on column order.

- [ ] **Step 4: Run focused tests and inspect the insert path**

Run:

```powershell
mvn "-Dtest=ProductBomSchemaTest,ErpApiIntegrationTest" test
```

Expected: PASS; verify the sales create/update request exercises `SalesOrderServiceImpl.saveItems()` and each created detail row has non-null timestamps.

- [ ] **Step 5: Add MySQL application-path coverage**

Extend `FlywayMigrationMySqlTest` with a Spring/MyBatis-capable test fixture, or create a dedicated Testcontainers integration test that starts a disposable migrated MySQL database and invokes `SalesOrderService.create` and `update` using valid authenticated/current-user setup. Do not count raw JDBC rows that manually supply timestamps as application-path proof.

The assertions must verify both initial and replacement detail rows have non-null `created_at`/`updated_at` and that the update transaction succeeds.

- [ ] **Step 6: Run the dedicated test when Docker is available**

Run:

```powershell
mvn "-Dtest=FlywayMigrationMySqlTest" test
```

Expected: 3 existing Flyway cases plus the new application-path case pass against a disposable MySQL 8.4 container. If Docker is unavailable, record the exact infrastructure failure and leave this step unchecked; do not substitute a persistent database.

- [ ] **Step 7: Commit this task only when requested**

```powershell
git add erp-server/src/main/java/com/example/erp/sales/entity/SalesOrderItem.java erp-server/src/test/resources/schema-test.sql erp-server/src/test/resources/data-test.sql erp-server/src/test/java/com/example/erp/migration/ProductBomSchemaTest.java erp-server/src/test/java/com/example/erp/ErpApiIntegrationTest.java erp-server/src/test/java/com/example/erp/migration/FlywayMigrationMySqlTest.java
git commit -m "fix: persist sales item audit timestamps"
```

Do not commit unless the user asks for a commit.

### Task 2: Make BOM Numeric Semantics Explicit and Portable

**Files:**
- Modify: `erp-server/src/main/java/com/example/erp/bom/dto/ProductBomRequest.java:3-30`
- Modify: `erp-server/src/main/java/com/example/erp/bom/service/impl/ProductBomServiceImpl.java:148-174`
- Modify: `erp-server/src/test/java/com/example/erp/bom/ProductBomIntegrationTest.java:70-85`
- Modify: `erp-web/src/mock/service.ts:265-284`
- Modify: `erp-web/src/components/bom/BomEditorDrawer.vue:28-35`
- Modify: `erp-web/tests/bom-api.test.ts:16-48`
- Modify: `erp-web/tests/bom-editor.test.ts:8-58`

**Interfaces:**
- Consumes: `ProductBomRequest.Item` JSON fields `quantity`, `lossRate`, `sequenceNo`.
- Produces: API and Mock reject the same finite, range, scale, and integer-invalid inputs before database rounding can vary by engine.

- [ ] **Step 1: Add failing backend and Mock cases from the canonical table**

Use JSON literals in MockMvc for five-decimal values and non-integer `sequenceNo`; use direct Mock service payloads cast through `unknown` for `NaN`/`Infinity` so TypeScript type declarations cannot hide runtime behavior.

```ts
await expect(mockService.bomCreate({
  finishedItemId: 1,
  versionNo: 'BAD-SCALE',
  items: [{ materialItemId: 4, quantity: 1.00001, lossRate: 0, unit: '张', sequenceNo: 1 }],
})).rejects.toThrow('BOM 用量最多保留 4 位小数')

await expect(mockService.bomCreate({
  finishedItemId: 1,
  versionNo: 'BAD-SEQUENCE',
  items: [{ materialItemId: 4, quantity: 1, lossRate: 0, unit: '张', sequenceNo: 1.5 }],
})).rejects.toThrow('BOM 明细排序号必须为非负整数')
```

- [ ] **Step 2: Run the focused tests and confirm the new cases fail**

Run:

```powershell
cd erp-server
mvn "-Dtest=ProductBomIntegrationTest" test
cd ..\erp-web
npm test -- bom-api.test.ts bom-editor.test.ts
```

Expected: failures for scale and non-finite/integer cases on the current implementation.

- [ ] **Step 3: Add backend request-boundary validation**

Add `@Digits(integer = 14, fraction = 4)` to `quantity`, and `@Digits(integer = 4, fraction = 4)` to `lossRate`, retaining current `@DecimalMin`/`@DecimalMax`. Keep `sequenceNo` as `Integer`, then add a defensive service check only for non-null values supplied through non-controller callers.

```java
@NotNull @DecimalMin("0.0001") @Digits(integer = 14, fraction = 4) BigDecimal quantity,
@NotNull @DecimalMin("0.0000") @DecimalMax("100.0000") @Digits(integer = 4, fraction = 4) BigDecimal lossRate,
@NotNull @Min(0) Integer sequenceNo
```

Choose and document exact messages for scale violations, for example `BOM 用量最多保留 4 位小数` and `损耗率最多保留 4 位小数`; configure annotation messages so API tests do not rely on provider-default English text.

- [ ] **Step 4: Add equivalent Mock and form validation**

Introduce small pure functions in `mock/service.ts`, local to the module:

```ts
const isFiniteNumber = (value: unknown): value is number =>
  typeof value === 'number' && Number.isFinite(value)
const hasAtMostScale = (value: number, scale: number) =>
  Number.isInteger(value * 10 ** scale)
```

Validate `quantity`, `lossRate`, and `sequenceNo` before comparisons. Reject wrong type, `NaN`, and infinities. In `BomEditorDrawer.vue`, apply the same finite/scale/integer checks before emitting `submit`, using the exact backend messages.

- [ ] **Step 5: Run focused tests and confirm they pass**

Run:

```powershell
cd erp-server
mvn "-Dtest=ProductBomIntegrationTest" test
cd ..\erp-web
npm test -- bom-api.test.ts bom-editor.test.ts
npx vue-tsc --noEmit -p tsconfig.app.json
```

Expected: all targeted cases pass; existing four-decimal happy-path cases still retain exact values.

- [ ] **Step 6: Commit this task only when requested**

```powershell
git add erp-server/src/main/java/com/example/erp/bom/dto/ProductBomRequest.java erp-server/src/main/java/com/example/erp/bom/service/impl/ProductBomServiceImpl.java erp-server/src/test/java/com/example/erp/bom/ProductBomIntegrationTest.java erp-web/src/mock/service.ts erp-web/src/components/bom/BomEditorDrawer.vue erp-web/tests/bom-api.test.ts erp-web/tests/bom-editor.test.ts
git commit -m "fix: enforce BOM numeric contract"
```

Do not commit unless the user asks for a commit.

### Task 3: Align Image URL and BOM Error Semantics Across Adapters

**Files:**
- Modify: `erp-server/src/main/java/com/example/erp/inventory/service/impl/InventoryServiceImpl.java:19-20`
- Modify: `erp-server/src/main/java/com/example/erp/bom/service/impl/ProductBomServiceImpl.java:74-174`
- Modify: `erp-web/src/mock/service.ts:243-284,357-364`
- Modify: `erp-web/src/components/catalog/CatalogEditorDrawer.vue:34-41`
- Modify: `erp-server/src/test/java/com/example/erp/inventory/InventoryItemIntegrationTest.java:104-161`
- Modify: `erp-server/src/test/java/com/example/erp/bom/ProductBomIntegrationTest.java:70-140`
- Modify: `erp-web/tests/catalog-api.test.ts:16-32`
- Modify: `erp-web/tests/bom-api.test.ts:16-48`
- Modify: `erp-web/tests/bom-disabled-material.test.ts:30-38`

**Interfaces:**
- Consumes: catalog `imageUrl`, BOM create/update payloads, existing `BusinessException` messages.
- Produces: equivalent accepted/rejected inputs and text messages in form prechecks, Mock service errors, and real API business errors.

- [ ] **Step 1: Write parameterized or table-driven regressions before changing messages**

Add the URL vectors from the canonical table to backend MockMvc and Mock API tests. For BOM add cases for missing material, disabled material, finished-good material, invalid finished product, non-draft edit, duplicate material, self-reference, and stale version.

```java
mvc.perform(post("/api/inventory/items").header("Authorization", admin)
        .contentType(MediaType.APPLICATION_JSON).content(json(payloadWithImage("https://"))))
    .andExpect(status().isBadRequest())
    .andExpect(jsonPath("$.message").value("图片地址只允许项目内相对路径或 HTTPS"));
```

- [ ] **Step 2: Run focused tests and confirm current drift is exposed**

Run:

```powershell
cd erp-server
mvn "-Dtest=InventoryItemIntegrationTest,ProductBomIntegrationTest" test
cd ..\erp-web
npm test -- catalog-api.test.ts bom-api.test.ts bom-disabled-material.test.ts
```

Expected: Mock message and URL-vector failures before implementation is updated.

- [ ] **Step 3: Define one browser-safe URL predicate and reuse it locally**

In `mock/service.ts` use the platform `URL` parser for absolute URLs and explicit rules for project-relative paths:

```ts
const safeImageUrl = (value: unknown) => {
  const image = String(value ?? '').trim()
  if (!image) return true
  if (/^\/(?!\/)/.test(image)) return true
  try {
    const url = new URL(image)
    return url.protocol === 'https:' && Boolean(url.hostname) && !url.username && !url.password
  } catch {
    return false
  }
}
```

Give `CatalogEditorDrawer.vue` the same predicate (or a small project utility shared with Mock if the existing build setup supports it) and the exact text `图片地址只允许项目内相对路径或 HTTPS`. Preserve backend behavior unless a test proves it disagrees with this documented rule.

- [ ] **Step 4: Consolidate BOM business messages**

Use the real service messages as canonical in Mock:

```ts
const BOM_ERRORS = {
  finished: 'BOM 成品必须是启用的成品',
  materialMissing: 'BOM 物料不存在',
  materialInvalid: 'BOM 明细只能选择启用的生产物料',
  draftOnly: '仅草稿 BOM 可编辑',
  stale: 'BOM 已被其他用户修改，请刷新后重试',
} as const
```

Adjust `ProductBomServiceImpl` only where required to make the failure order deterministic: existence before type/status, and active/draft checks before update mutation. Do not force the Mock transport to invent HTTP response envelopes; adapter tests should assert thrown message while real API tests assert status and JSON message.

- [ ] **Step 5: Re-run focused tests and verify no semantic regression**

Run:

```powershell
cd erp-server
mvn "-Dtest=InventoryItemIntegrationTest,ProductBomIntegrationTest" test
cd ..\erp-web
npm test -- catalog-api.test.ts bom-api.test.ts bom-disabled-material.test.ts
```

Expected: all URL and BOM vectors agree on acceptance/rejection and canonical text; real API retains 400 for validation/business errors and 409 for optimistic-lock conflict.

- [ ] **Step 6: Commit this task only when requested**

```powershell
git add erp-server/src/main/java/com/example/erp/inventory/service/impl/InventoryServiceImpl.java erp-server/src/main/java/com/example/erp/bom/service/impl/ProductBomServiceImpl.java erp-server/src/test/java/com/example/erp/inventory/InventoryItemIntegrationTest.java erp-server/src/test/java/com/example/erp/bom/ProductBomIntegrationTest.java erp-web/src/mock/service.ts erp-web/src/components/catalog/CatalogEditorDrawer.vue erp-web/tests/catalog-api.test.ts erp-web/tests/bom-api.test.ts erp-web/tests/bom-disabled-material.test.ts
git commit -m "fix: align catalog and BOM adapter validation"
```

Do not commit unless the user asks for a commit.

### Task 4: Prove BOM Conflict Recovery in the UI

**Files:**
- Modify: `erp-web/tests/bom-editor.test.ts:8-58`
- Modify: `erp-web/tests/bom-api.test.ts:16-48`
- Modify: `erp-web/e2e/real-adapter.spec.ts:124-212`

**Interfaces:**
- Consumes: `bomApi.update(id, payload)` rejection with `BOM 已被其他用户修改，请刷新后重试` and the existing `save()` behavior in `views/bom/index.vue`.
- Produces: Regression proof that a failed optimistic update neither closes the drawer nor destroys user-entered version, material, quantity, loss, unit, sequence, and row version state.

- [ ] **Step 1: Add a failing component test for 409 input preservation**

Mount the BOM page or its drawer with a mocked `bomApi.update` rejection. Enter a non-default quantity and remark, submit, then assert the drawer is still visible and input values are unchanged.

```ts
vi.mocked(bomApi.update).mockRejectedValueOnce(new Error('BOM 已被其他用户修改，请刷新后重试'))
await wrapper.get('[aria-label="BOM 用量"]').setValue('2.5000')
await wrapper.get('textarea').setValue('保留的备注')
await wrapper.getByRole('button', { name: '保存草稿' }).trigger('click')
await flushPromises()
expect(wrapper.find('.el-drawer').isVisible()).toBe(true)
expect(wrapper.get('[aria-label="BOM 用量"]').element.value).toBe('2.5')
expect(wrapper.get('textarea').element.value).toBe('保留的备注')
```

Use selectors that actually exist in the component; add stable `aria-label` only if current semantic labels cannot target the control.

- [ ] **Step 2: Add a failing Mock stale-version test**

Create a DRAFT BOM, update it once to increment `rowVersion`, then submit the original payload and assert the canonical stale message. This must be distinct from the current active-version editing test.

- [ ] **Step 3: Run frontend unit tests and confirm the stale path or UI assertion fails first**

Run:

```powershell
cd erp-web
npm test -- bom-api.test.ts bom-editor.test.ts
```

Expected: tests fail until the behavior/selectors are correctly wired.

- [ ] **Step 4: Implement only behavior required by the regression**

Retain the existing success-only close behavior. If the test finds a reactive reset, change `BomEditorDrawer` watchers so they initialize only when opening a distinct record, never in the rejected save path. Do not automatically refresh stale data: preservation lets the user decide whether to copy/reload.

- [ ] **Step 5: Add real-adapter proof without persistent data**

In the existing isolated H2 real-adapter test, create a draft BOM, update it through one request to advance `rowVersion`, then attempt the stale UI/API update. Assert HTTP 409 message and that the visible editor still contains the unsaved edited values. Keep all mutations inside the test server lifecycle.

- [ ] **Step 6: Run the targeted UI suites**

Run:

```powershell
npm test -- bom-api.test.ts bom-editor.test.ts
npm run test:e2e:real
$env:E2E_PORT='5176'
npx playwright test e2e/bom.spec.ts
```

Expected: tests pass and the UI scenario confirms no drawer closure or field reset on 409.

- [ ] **Step 7: Commit this task only when requested**

```powershell
git add erp-web/tests/bom-editor.test.ts erp-web/tests/bom-api.test.ts erp-web/e2e/real-adapter.spec.ts erp-web/src/components/bom/BomEditorDrawer.vue erp-web/src/views/bom/index.vue
git commit -m "test: cover BOM conflict recovery"
```

Do not commit unless the user asks for a commit.

### Task 5: Revalidate, Update Evidence, and Close the Plan Truthfully

**Files:**
- Modify: `docs/audits/2026-08-26-generic-product-bom-gap-closure-verification.md`
- Review: `docs/superpowers/plans/2026-08-20-generic-erp-product-bom-completion.md`
- Review: `README.md`

**Interfaces:**
- Consumes: passing test output and explicit Docker/Testcontainers availability status.
- Produces: dated, reproducible verification evidence that distinguishes passed checks, unavailable infrastructure, unexecuted persistent operations, and remaining risks.

- [ ] **Step 1: Run code-level and H2 verification**

Run:

```powershell
cd erp-server
mvn test

cd ..\erp-web
npm test
npx vue-tsc --noEmit -p tsconfig.app.json
npm run build
npm run test:e2e:real
$env:E2E_PORT='5176'
npx playwright test e2e/erp.spec.ts e2e/catalog.spec.ts e2e/bom.spec.ts e2e/visual-matrix.spec.ts
```

Expected: every command exits 0. Capture totals, date/time, and warnings separately from failures.

- [ ] **Step 2: Run disposable MySQL verification only after Docker availability is confirmed**

First perform a non-destructive Docker availability check:

```powershell
docker version --format '{{.Server.Version}}'
```

If it prints a server version, run:

```powershell
cd erp-server
mvn "-Dtest=FlywayMigrationMySqlTest" test
```

Expected: disposable MySQL 8.4 migration and application-path sales item timestamp checks pass. If Docker is unavailable, record the command output as an infrastructure block, leave MySQL verification unclaimed, and do not start Compose or touch named volumes.

- [ ] **Step 3: Re-run neutralization and structural scans**

Run:

```powershell
cd ..
rg -n -i --glob '!node_modules/**' --glob '!.git/**' --glob '!target/**' --glob '!test-results/**' --glob '!playwright-report/**' "东兴家具|家具|furniture|FurnitureBom|furniture-placeholder|V3__furniture" .
git diff --check
git status --short
```

Expected: legacy content/file-name scans have no matches; `git diff --check` has no whitespace errors. Treat CRLF conversion notices as warnings, not `diff --check` failures.

- [ ] **Step 4: Write a dated verification report**

Create `docs/audits/2026-08-26-generic-product-bom-gap-closure-verification.md` with:

```markdown
# 通用产品/BOM 契约缺口修复验证

**验证日期：** 2026-08-26
**持久库操作：** 未执行

| Command | Exit | Evidence | Scope |
|---|---:|---|---|
| `mvn test` | 0 | exact count | H2/application |
| `mvn "-Dtest=FlywayMigrationMySqlTest" test` | 0 or blocked | exact Docker/Testcontainers result | disposable MySQL only |
| `npm test` | 0 | exact count | Mock/components |
| `npm run test:e2e:real` | 0 | exact count | isolated H2 real adapter |
```

State separately whether the 2026-08-20 completion plan's L25, L28, L30, L34, L55, and L57 are now evidenced. Never mark L34/L57 complete if the current disposable MySQL command remains blocked.

- [ ] **Step 5: Review final diff and avoid unrelated churn**

Inspect only task-related paths, ensure no secrets/test artifacts are staged, and confirm no persistent database operation occurred.

```powershell
git diff -- erp-server/src/main/java/com/example/erp/sales/entity/SalesOrderItem.java erp-server/src/test/resources/schema-test.sql erp-server/src/test/resources/data-test.sql erp-server/src/main/java/com/example/erp/bom erp-web/src/mock/service.ts erp-web/src/components/catalog/CatalogEditorDrawer.vue erp-web/src/components/bom erp-web/tests erp-web/e2e/real-adapter.spec.ts docs/audits
git diff --check
git status --short
```

- [ ] **Step 6: Commit this task only when requested**

```powershell
git add docs/audits/2026-08-26-generic-product-bom-gap-closure-verification.md
git commit -m "docs: record product BOM contract verification"
```

Do not commit unless the user asks for a commit.

## Plan Self-Review

- **Spec coverage:** Task 1 closes MySQL/H2/entity audit-field parity; Task 2 closes finite/scale/integer behavior; Task 3 closes URL and BOM error drift; Task 4 turns the existing 409-preservation behavior into an enforced regression; Task 5 records all validation honestly, including Docker unavailability.
- **Safety coverage:** No task executes a persistent migration, DDL, data repair, deployment, or named-volume operation. Testcontainers remains disposable and is conditional on a non-destructive Docker availability check.
- **Placeholder scan:** Every task names exact files, expected behavior, focused commands, and commit scope. Commit steps are explicitly user-request-only.
- **Interface consistency:** Backend `BusinessException` messages are canonical; Mock throws those messages; browser form prechecks use those messages; real API assertions additionally check HTTP status/envelope.

## Execution Handoff

Plan complete and saved to `docs/superpowers/plans/2026-08-26-generic-erp-product-bom-contract-gap-closure.md`.

1. **Subagent-Driven (recommended):** Dispatch a fresh subagent per task, review between tasks, fast iteration.
2. **Inline Execution:** Execute tasks in this session using `executing-plans`, with checkpoints after each task.
