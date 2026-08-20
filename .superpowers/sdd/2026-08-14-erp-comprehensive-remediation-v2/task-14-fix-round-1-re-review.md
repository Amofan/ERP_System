# Task 14 Fix Round 1 Scoped Re-review

## Scope

本轮只复核上一轮 7 个 findings，不扩展为新的全量审计。复核范围为：

- `erp-web/src/layouts/DefaultLayout.vue`
- `erp-web/src/components/layout/AppSidebar.vue`
- `erp-web/src/components/common/BusinessTablePage.vue`
- `erp-web/src/components/charts/EChart.vue`
- `erp-web/src/views/reports/sales.vue`
- `erp-web/e2e/visual-matrix.spec.ts`
- Task 14 fix round 1 的最新 Playwright、图片审计和控制器验证证据

未编辑产品代码，未运行 Compose、Docker、数据库、migration、DDL、部署或持久服务。

## Verdict

- Critical: **0**
- Important: **1**
- Minor: **2**
- 已解决: **5/7 个原 findings 的核心问题**
- 部分解决: **2/7**，其中一个仍为 Important，另一个可降级为 Minor 限制

结论：修复轮已经消除导航、可见 KPI、报表双系列、整页模糊和供应商核心操作方面的阻塞问题。Task 14 视觉验收可以继续推进，但销售报表默认 Mock 仍显示与适配器返回不一致的硬编码业务数据，不能仅作为像素限制忽略。

## Findings

### Important

#### [I1] 默认 Mock 销售报表仍替换适配器返回的 KPI、趋势和分类数据

状态：**上一轮 Finding 3 部分解决，仍需处理。**

`erp-web/src/views/reports/sales.vue:105-118` 仍以 `apiAdapter.isMock && !hasActiveFilters && orderCount === 42` 为条件，把接口返回替换为 `reportData` 中的固定 KPI、趋势和分类数据。默认 Mock 服务实际按销售记录聚合返回数据，而当前页面在无筛选时不展示这些返回值；一旦增加筛选，又切回真实聚合值，造成同一页面的数据语义不连续。

本轮已恢复销售额柱状图和成本折线图双系列：`erp-web/src/views/reports/sales.vue:126-134`，并通过 `EChart.vue:11-23,37` 暴露系列名称/类型，由 `visual-matrix.spec.ts:93-99` 明确断言。因此“双系列缺失”已经解决，但“硬编码视觉数据覆盖业务返回”尚未解决。

建议在后续小修中二选一：直接使用 `data.value`；或让 Mock service 的确定性 seed 本身产出目标展示数据，使页面、筛选和导出始终共享同一数据源。不要继续在视图层按 `orderCount === 42` 切换数据契约。

### Minor

#### [M1] Canvas 和重叠结构检查仍不是完整证明，但可作为已记录限制

状态：**上一轮 Finding 6 已显著改善，可降级为 Minor。**

`erp-web/e2e/visual-matrix.spec.ts:84-104` 已新增真实导航、应收 KPI、报表双系列、供应商清晰度和核心控件断言，补上了上一轮最重要的测试空洞。

剩余限制是 `visual-matrix.spec.ts:158-169` 中 `samples.every(...)` 在没有 canvas 时仍会得到 `true`，且 alpha 采样不能完全区分内容图形和纯不透明背景；`expectNoControlOverlap` 也仍只覆盖选定控件组。考虑到 required landmarks、页面契约断言和固定截图比较会共同捕获大多数实际退化，且最新 30 视口均通过，本阶段按用户的完成度要求可记录为非阻塞限制。

#### [M2] 主 Task 14 报告未同步修复轮事实

状态：**上一轮 Finding 7 的运行证据已解决，文档包装仍需同步。**

最新 `task-14-fix-round-1-image-audit.log` 记录 Source 10、Reference 30、Actual 30、Diff 0、Failures 0，且当前 30 张 actual 的 SHA-256 与该审计完全匹配；修复轮三张 actual contact sheet 也已生成。因此旧的“最终图片证据已过期”问题在修复轮证据包中已解决。

但 `task-14-report.md:50-51,75,84` 仍引用不存在的 `erp-web/test-results/visual/final-actual-contact-sheet.png`、旧 contact hash，并继续描述已经移除的 Supplier blur。此问题只影响报告准确性，不影响当前实现或 33/33 验收结果，可在交付汇总时同步修正。

## Resolution Of Previous Findings

| Previous finding | Current status | Evidence |
|---|---|---|
| 1. 导航被隐藏、错误高亮、采购侧栏归零 | **Resolved** | `AppSidebar.vue:20-23,35-43` 使用真实路由且不再隐藏菜单；`DefaultLayout.vue:110-126` 不再把采购侧栏设为 0；`visual-matrix.spec.ts:84-91` 验证十条桌面导航和当前项。 |
| 2. 应收 KPI 被隐藏且测试豁免 | **Resolved** | `DefaultLayout.vue:45-54` 改为紧凑 KPI 尺寸；`BusinessTablePage.vue:228-243` 保持 summary grid 可见；原桌面豁免已删除，`visual-matrix.spec.ts:94` 显式要求可见。 |
| 3. 报表硬编码且缺少成本线 | **Partially resolved, Important remains** | 成本折线和双系列断言已恢复；默认 Mock 的 KPI、趋势、分类覆盖仍在 `sales.vue:105-118`。 |
| 4. Supplier 整页 blur | **Resolved** | `DefaultLayout.vue` 已无 `filter: blur(...)`；`visual-matrix.spec.ts:100-103` 要求 app shell `filter: none`。 |
| 5. Supplier 编码筛选和导出被移入额外 popover | **Resolved** | `BusinessTablePage.vue:41,174-185` 恢复全部搜索字段和直接导出按钮；额外 popover 已移除；视觉测试显式验证两个控件可见。 |
| 6. 结构测试不足 | **Mostly resolved, Minor limitation** | 已增加导航和页面契约断言；canvas 空集合/alpha 采样及有限 overlap 分组仍是低风险缺口。 |
| 7. 图片审计和 contact sheet 过期 | **Resolved in fix evidence; report sync remains Minor** | fix-round-1 audit 与当前 actual 全部匹配，三张新 contact sheet 已存在；主报告仍保留旧描述。 |

## Verification Evidence Reviewed

- `task-14-fix-round-1-final-e2e.log`: **33 passed (1.9m)**，单 worker，10 页 x 3 viewport 全部通过。
- 控制器 fresh `vue-tsc`: exit **0**。
- `task-14-fix-round-1-controller-vitest.log`: **12 files / 86 tests passed**。
- `task-14-fix-round-1-controller-build.log`: exit **0**，生产构建完成。
- `task-14-fix-round-1-image-audit.log`: Source **10**、Reference **30**、Actual **30**、Diff **0**、Failures **0**；当前 actual hash 复核 mismatch **0**。

## Final Assessment

当前没有 Critical，也没有仍影响导航、应收 KPI 可见性、报表双系列、Supplier 清晰度或供应商核心交互的未修复问题。唯一 Important 是默认 Mock 报表仍用视图层硬编码数据覆盖适配器返回。两个 Minor 均可在本阶段作为已记录限制，不应重新升级为 Task 14 阻塞。
