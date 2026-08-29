# 产品/BOM 回归与计划收口 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 补齐产品/BOM契约计划中未被当前测试覆盖的前端回归、页面级409恢复、后端精确错误文本断言，并把现行与历史计划文档收口为可追溯状态。

**Architecture:** 不改变已通过真实 API、H2、MySQL 和 Compose 验证的业务实现；只增加表驱动测试和必要的语义选择器，使 Mock、抽屉、页面与后端错误契约可以独立回归。文档以本计划为唯一后续待办，旧计划只增加状态/链接，不伪造无法复核的历史“先失败”证据。

**Tech Stack:** Java 17, Spring Boot 3.5, MockMvc, Vue 3, TypeScript, Vitest, Vue Test Utils, Element Plus, Playwright, MySQL 8.4 Testcontainers.

> **执行状态（2026-08-26）：** 已完成。Task 1-4 的实现与最终门禁均有本轮证据，见 `docs/audits/2026-08-26-generic-product-bom-gap-closure-verification.md`。后端数值 Bean Validation 的精确断言采用真实接口返回的完整字段前缀文本；没有改动生产异常处理。下方复选框保留为原始交接分解，实际状态以本段和验证报告为准。

## Global Constraints

- 保持 `/api/boms`、`bom:*`、`/catalog/items`、`/production/boms`、`product_bom` 与 `product_bom_item` 的外部契约不变。
- 不新增依赖，不改变业务校验顺序、持久结构或 Flyway V1-V4 内容。
- 所有 BOM 数值回归使用当前标准消息：`BOM 用量必须大于 0`、`BOM 用量最多保留 4 位小数`、`损耗率必须在 0 到 100 之间`、`损耗率最多保留 4 位小数`、`BOM 明细排序号必须为非负整数`。
- 页面级409测试必须断言保存失败后抽屉未关闭、编辑的版本号/备注/用量仍在；真实 E2E 继续保留为端到端证明，但不替代该单测。
- 本计划不执行持久 MySQL migration、DDL、DML、数据修复或卷删除；Compose 验收只使用已运行服务进行只读页面烟测。
- 不追写“变更前测试必然失败”的复选框；该历史事实未保留可复核日志。

---

## Files and Responsibilities

- Modify: `erp-web/tests/bom-api.test.ts` - 完整覆盖 Mock BOM 数值与业务错误契约，且验证拒绝不写入记录。
- Modify: `erp-web/tests/bom-editor.test.ts` - 以表驱动方式覆盖抽屉的全部无效数值组合及不提交行为。
- Create: `erp-web/tests/bom-page.test.ts` - 在页面级模拟 stale 409，验证编辑器保持打开且本地值不丢失。
- Modify: `erp-web/src/components/bom/BomEditorDrawer.vue` - 仅在缺少可定位语义标签时添加稳定的 `aria-label`，不改变交互。
- Modify: `erp-server/src/test/java/com/example/erp/bom/ProductBomIntegrationTest.java` - 将 BOM 业务错误断言从包含匹配收紧为完全相等。
- Modify: `docs/superpowers/plans/2026-08-20-generic-erp-product-bom-completion.md` - 修正执行状态并链接本计划。
- Modify: `docs/superpowers/plans/2026-08-26-generic-erp-product-bom-contract-gap-closure.md` - 添加执行状态说明，但不伪造历史失败证据。
- Modify: `docs/superpowers/plans/2026-08-15-erp-persistent-environment-closure.md`、`docs/superpowers/plans/2026-08-14-erp-comprehensive-remediation-v2.md`、`docs/superpowers/plans/2026-08-14-erp-plan-gap-closure.md`、`docs/superpowers/plans/2026-08-15-ant-design-pro-ui.md` - 添加历史/替代状态和指向最新审计的链接。
- Modify: `docs/audits/2026-08-26-generic-product-bom-gap-closure-verification.md` - 记录精准测试结果和文档状态。

### Task 1: Complete the Mock and Drawer Numeric Matrix

**Files:**
- Modify: `erp-web/tests/bom-api.test.ts:25-48`
- Modify: `erp-web/tests/bom-editor.test.ts:44-74`

**Interfaces:**
- Consumes: `bomApi.create(payload)` in Mock mode and `BomEditorDrawer` `submit` event.
- Produces: Every canonical invalid runtime value throws the current message and never creates a BOM or emits `submit`.

- [ ] **Step 1: Add table-driven Mock numeric regressions**

Replace the one-off numeric assertions with a vector table. Keep `validItem` as the base and give every case a unique `versionNo`.

```ts
const numericCases = [
  [{ quantity: 0 }, 'BOM 用量必须大于 0'],
  [{ quantity: Number.NaN }, 'BOM 用量必须大于 0'],
  [{ quantity: Number.POSITIVE_INFINITY }, 'BOM 用量必须大于 0'],
  [{ quantity: 1.00001 }, 'BOM 用量最多保留 4 位小数'],
  [{ lossRate: -0.0001 }, '损耗率必须在 0 到 100 之间'],
  [{ lossRate: 100.00001 }, '损耗率必须在 0 到 100 之间'],
  [{ lossRate: Number.NaN }, '损耗率必须在 0 到 100 之间'],
  [{ lossRate: Number.POSITIVE_INFINITY }, '损耗率必须在 0 到 100 之间'],
  [{ lossRate: 1.00001 }, '损耗率最多保留 4 位小数'],
  [{ sequenceNo: -1 }, 'BOM 明细排序号必须为非负整数'],
  [{ sequenceNo: 1.5 }, 'BOM 明细排序号必须为非负整数'],
  [{ sequenceNo: Number.NaN }, 'BOM 明细排序号必须为非负整数'],
  [{ sequenceNo: Number.POSITIVE_INFINITY }, 'BOM 明细排序号必须为非负整数'],
] as const
```

For each rejected create, call `bomApi.list` and assert no record has the case version number.

- [ ] **Step 2: Add equivalent drawer vectors**

Expand `invalidItems` to contain the same thirteen invalid values. For every mounted drawer, click the save command, assert `submit` is undefined, and assert the drawer remains visible.

```ts
await wrapper.get('button[type="button"].el-button--primary').trigger('click')
expect(wrapper.emitted('submit')).toBeUndefined()
expect(wrapper.find('.el-drawer').isVisible()).toBe(true)
```

- [ ] **Step 3: Add missing Mock business-error vectors**

In `bom-api.test.ts`, add exact-message rejections for a raw-material finished item, duplicate material ID and self-reference. Assert list state still lacks each rejected version.

```ts
await expect(bomApi.create({ ...payload('INVALID-FINISHED', validItem), finishedItemId: 4 })).rejects.toThrow('BOM 成品必须是启用的成品')
await expect(bomApi.create({ ...payload('DUPLICATE', validItem), items: [validItem, { ...validItem, quantity: 2 }] })).rejects.toThrow('BOM 物料不能重复')
await expect(bomApi.create(payload('SELF', { ...validItem, materialItemId: 1 }))).rejects.toThrow('BOM 不能引用成品自身')
```

- [ ] **Step 4: Run the focused frontend contract tests**

Run:

```powershell
cd erp-web
npm test -- bom-api.test.ts bom-editor.test.ts
```

Expected: both files pass, all canonical invalid values reject before a Mock record is created or a drawer submits.

### Task 2: Add a Page-Level 409 Preservation Regression

**Files:**
- Create: `erp-web/tests/bom-page.test.ts`
- Modify: `erp-web/src/components/bom/BomEditorDrawer.vue` only if semantic labels cannot target version, remark and quantity inputs.

**Interfaces:**
- Consumes: `bomApi.list`, `bomApi.get`, `bomApi.update`, `loadLookup`, `useAuthStore`, and the drawer `submit` event.
- Produces: A rejected `bomApi.update` with the stale message leaves the page's `drawerOpen` true and leaves the drawer's local edited values unchanged.

- [ ] **Step 1: Write the page fixture and mocks**

Mock `bomApi.list` with one DRAFT BOM, `bomApi.get` with its complete item list, `bomApi.update` with `new Error('BOM 已被其他用户修改，请刷新后重试')`, `loadLookup` with one finished product, and `useAuthStore().hasPermission` with `true` for BOM permissions. Stub `ElMessage` methods so the assertion is not coupled to DOM notifications.

```ts
vi.mock('@/api/bom', () => ({ bomApi: { list: vi.fn(), get: vi.fn(), update: vi.fn(), create: vi.fn(), activate: vi.fn(), archive: vi.fn() } }))
vi.mock('@/api/lookups', () => ({ loadLookup: vi.fn() }))
vi.mock('@/stores/auth', () => ({ useAuthStore: () => ({ hasPermission: () => true }) }))
```

- [ ] **Step 2: Make editor fields semantically targetable only when needed**

Prefer `getByLabel` against existing Element Plus form labels. If that fails, add only `BOM 版本号`, `BOM 备注`, and `BOM 用量` labels to the editor/material controls. Do not add test-only data attributes when an accessible name suffices.

- [ ] **Step 3: Assert local edits survive the stale save**

Open the DRAFT BOM in edit mode, fill version number, remark and quantity, click `保存草稿`, then wait for the rejected promise.

```ts
await expect(bomApi.update).toHaveBeenCalledWith(7, expect.objectContaining({ versionNo: 'V1-LOCAL', remark: '保留的备注' }))
expect(wrapper.find('.el-drawer').isVisible()).toBe(true)
expect(wrapper.getByLabelText('BOM 版本号')).toHaveValue('V1-LOCAL')
expect(wrapper.getByLabelText('BOM 备注')).toHaveValue('保留的备注')
expect(wrapper.getByLabelText('BOM 用量')).toHaveValue(4.25)
```

Also assert `bomApi.list` is not called again after the rejected update, because stale recovery must not silently replace local input.

- [ ] **Step 4: Run the focused page test and existing real proof**

Run:

```powershell
cd erp-web
npm test -- bom-page.test.ts bom-api.test.ts bom-editor.test.ts
npm run test:e2e:real
```

Expected: the page regression and isolated H2 real-adapter suite pass; the latter still proves the full browser/API path.

### Task 3: Tighten Backend Error Assertions

**Files:**
- Modify: `erp-server/src/test/java/com/example/erp/bom/ProductBomIntegrationTest.java:176-180`

**Interfaces:**
- Consumes: API error envelope field `$.message`.
- Produces: Canonical BOM business-message tests fail on any prefix/suffix drift instead of accepting substring matches.

- [ ] **Step 1: Change the helper to exact JSON-path matching**

Replace the `containsString` matcher in the four-argument `createExpecting` helper.

```java
.andExpect(jsonPath("$.message").value(message));
```

Do not change individual expected messages or production error handling.

- [ ] **Step 2: Run the focused backend contract suite**

Run:

```powershell
cd erp-server
mvn "-Dtest=ProductBomIntegrationTest,InventoryItemIntegrationTest" test
```

Expected: all URL, invalid finished product, duplicate, self-reference, material-state, draft-only, numeric and stale tests pass with exact messages.

### Task 4: Reconcile Plan and Evidence Status

**Files:**
- Modify: `docs/superpowers/plans/2026-08-20-generic-erp-product-bom-completion.md`
- Modify: `docs/superpowers/plans/2026-08-26-generic-erp-product-bom-contract-gap-closure.md`
- Modify: `docs/superpowers/plans/2026-08-15-erp-persistent-environment-closure.md`
- Modify: `docs/superpowers/plans/2026-08-14-erp-comprehensive-remediation-v2.md`
- Modify: `docs/superpowers/plans/2026-08-14-erp-plan-gap-closure.md`
- Modify: `docs/superpowers/plans/2026-08-15-ant-design-pro-ui.md`
- Modify: `docs/audits/2026-08-26-generic-product-bom-gap-closure-verification.md`
- Modify: `docs/audits/2026-08-26-plan-code-line-audit.md`

**Interfaces:**
- Consumes: passing Task 1-3 commands and current Compose/Flyway V4 evidence.
- Produces: one current follow-up plan, historical plans that cannot be mistaken for live requirements, and a verification report with exact post-change totals.

- [ ] **Step 1: Preserve history without inventing evidence**

Add a dated execution-status note to the 2026-08-26 gap-closure plan: Task 1 implementation is complete; Task 2-4 retain only the explicit residual coverage listed in this plan; historical “write failing test first” commands have no preserved before-state logs. Do not tick those historical steps solely from current passing tests.

- [ ] **Step 2: Make plan hierarchy explicit**

Change the 2026-08-20 completion plan status to completed with a link to this follow-up. Mark the 2026-08-14 comprehensive/gap-closure and 2026-08-15 Ant Design documents as historical or not adopted, with a link to the 2026-08-26 audit. Append a note to the persistent-environment closure plan that the current persistent schema advanced from its historical V2 state to V4 under later explicit user approvals.

- [ ] **Step 3: Record exact verification evidence**

Append command totals and warning-only outputs to the verification report. Record that the post-approval persistent database is already V4, normal Compose remains `FLYWAY_ENABLED=false`, and no database write occurs during the follow-up test commands.

- [ ] **Step 4: Run final verification and inspect changes**

Run:

```powershell
cd erp-server
mvn test
mvn "-Dtest=FlywayMigrationMySqlTest" test

cd ..\erp-web
npm test
npx vue-tsc --noEmit -p tsconfig.app.json
npm run build
npm run test:e2e:real
npm run test:e2e:compose

cd ..
rg -n -i --glob '!node_modules/**' --glob '!target/**' --glob '!dist/**' --glob '!test-results/**' --glob '!playwright-report/**' --glob '!docs/**' '东兴家具|家具|furniture|FurnitureBom|furniture-placeholder|V3__furniture' README.md docker-compose.yml erp-server erp-web sql
git diff --check
git status --short
```

Expected: all test/build commands exit 0; the residual scan exits 1 with no code/configuration matches; `git diff --check` has no whitespace errors. Treat the MySQL 8.4 Flyway support warning and Rollup large-chunk warning as warnings, not passing evidence by themselves.

## Plan Self-Review

- **Spec coverage:** The plan covers every confirmed residual from the 2026-08-26 audit: canonical frontend numeric vectors, Mock business errors, page-level stale preservation, precise backend messages, and plan/evidence governance.
- **Safety coverage:** No task changes schema/data, deletes volumes, commits, deploys, or widens credentials.
- **Placeholder scan:** Every task names files, exact assertions, expected messages, and verification commands.
- **Interface consistency:** All tests consume the existing `bomApi`, error-envelope messages and drawer events; no new public API is introduced.

## Execution Handoff

Plan saved to `docs/superpowers/plans/2026-08-26-product-bom-regression-and-plan-closure.md`.

1. **Subagent-Driven (recommended):** Implement each task independently, review the diff and targeted test after every task.
2. **Inline Execution:** Implement the tasks in this session, keeping the same verification gates.
