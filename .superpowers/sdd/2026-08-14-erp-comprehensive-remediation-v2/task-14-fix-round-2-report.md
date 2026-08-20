# Task 14 Fix Round 2 Report

## Status

`DONE`

本轮仅处理 fix round 1 复审中的唯一 Important：默认 Mock 销售报表不得在视图层以硬编码数据替换适配器返回的 KPI、趋势和分类数据。

## Root Cause And Fix

`erp-web/src/views/reports/sales.vue` 原先在 `apiAdapter.isMock && !hasActiveFilters && orderCount === 42` 时改用 `reportData`，导致无筛选页面显示固定视觉数据，而筛选、导出和适配器实际返回使用另一套数据。

本轮改动：

- 删除 `reportData` 导入和 `orderCount === 42` 分支。
- KPI 始终读取 `data.value.summary`。
- 销售额柱状图和成本折线图始终读取 `data.value.trend`。
- 产品占比 pie 始终读取 `data.value.category`。
- Mock 无筛选时仅保留字号、图例位置、柱宽等视觉样式，不替换任何业务值。
- 图例百分比从适配器分类金额计算占比，pie 原始数据保持不变，避免把金额直接显示成百分比。

## Regression Test

`erp-web/tests/sales-report.test.ts` 新增默认 Mock-shaped 响应回归：即使 `orderCount` 为 `42`，页面也必须显示适配器返回的 KPI，并把适配器返回的 trend/category 原样传入 ECharts。测试同时验证单分类金额的图例占比为 `100.0%`，而不是直接给金额追加 `%`。

首轮 RED：

- `task-14-fix-round-2-red.log`
- 结果：`1 failed / 3 passed`；适配器返回 `987,654`，页面错误显示固定 `1,234,567`。

目标 GREEN：

- `task-14-fix-round-2-unit-green.log`
- 结果：`4 passed`。

## Visual Review And References

移除业务值替换后，报表桌面 actual 与旧 reference 产生约 `0.13` 的真实数据差异，移动端仍在固定阈值内通过。`task-14-fix-round-2-report-triage.png` 对 expected/actual/diff 做了人工三联检查：布局、KPI、销售额柱、成本线和 donut 均清晰，无遮挡或空白。

只更新了两张失效的桌面 reference：

- `erp-web/e2e/baselines/reference/1600x900/reports-sales.png`
- `erp-web/e2e/baselines/reference/1920x1080/reports-sales.png`

`390x844` reference 未修改。前后 SHA-256 和更新命令记录在：

- `task-14-fix-round-2-baseline-hashes.log`
- `task-14-fix-round-2-baseline-update-run.log`

固定契约仍为 `threshold: 0.20`、`maxDiffPixelRatio: 0.08`、三个固定 viewport、viewport capture、单 worker，无 masks。

## Final Verification

- `npm run test:e2e -- e2e/visual-matrix.spec.ts`：`33 passed (2.0m)`。
- `npm test`：`12 passed` files，`87 passed` tests。
- `npx vue-tsc --noEmit -p tsconfig.app.json`：exit `0`。
- `npm run build`：exit `0`，`2317 modules transformed`。
- 报表聚焦三视口：`3 passed`。
- 最终图片审计：source `10`、reference `30`、actual `30`、diff `0`、failures `0`。

证据：

- `task-14-fix-round-2-final-e2e.log`
- `task-14-fix-round-2-full-vitest.log`
- `task-14-fix-round-2-final-typecheck.log`
- `task-14-fix-round-2-final-build.log`
- `task-14-fix-round-2-playwright-post-share.log`
- `task-14-fix-round-2-image-audit.log`

最终 actual contact sheet 已在完整 33 例之后重建：

- `task-14-fix-round-2-actual-1600x900-contact-sheet.png`
- `task-14-fix-round-2-actual-1920x1080-contact-sheet.png`
- `task-14-fix-round-2-actual-390x844-contact-sheet.png`

## Remaining Limits

- Canvas 非空采样和选定控件重叠检查仍不是形式化的完整视觉证明，但 required landmarks、真实系列断言和固定截图比较共同覆盖主要退化；该项保持为已记录 Minor。
- Playwright 的 `NO_COLOR`/`FORCE_COLOR` 环境警告和 Vite 的第三方 PURE 注释、大 chunk 警告仍存在，但未阻止测试或构建。

## Safety

- 未运行 Compose smoke 实测、Docker、数据库、migration、DDL、部署或远程操作。
- 未启动或遗留持久服务。
