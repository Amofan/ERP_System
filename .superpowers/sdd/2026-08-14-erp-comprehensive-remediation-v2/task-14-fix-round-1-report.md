# Task 14 Fix Round 1 Report

## Status

`DONE`

后续复审发现并修复了默认 Mock 销售报表在视图层覆盖适配器返回值的问题。该补充修复及更新后的 `87/87` 单测、`33/33` 视觉结果见 `task-14-fix-round-2-report.md`；本文件保留为 fix round 1 的完成记录。

Task 14 Steps 1-9 的评审修复于 2026-08-15 完成。固定视觉契约未放宽，最终 Mock 套件为 `33 passed (1.9m)`。Task 14 Step 10、Compose 实际执行及所有数据库、迁移、Docker、部署和持久化操作均未运行。

## Fixed Review Findings

1. 采购订单桌面恢复真实侧栏，不再通过页面变量将侧栏宽度设为零。
2. 应收账款桌面始终显示 `.summary-grid`，四项 KPI 可见且可读。
3. 侧栏使用 `route.path` 计算真实 active/`aria-current="page"`；十个有效菜单项在桌面均可见，不再隐藏菜单或伪造激活路由。
4. 销售报表在 Mock 和非 Mock 数据下始终配置“销售额”柱系列与“成本”折线系列。
5. 删除供应商页面级 `filter: blur(...)`，恢复供应商编码筛选与直接导出，不再把有效工具藏入为贴图适配而增加的弹层。
6. 报表结构断言不再相信父组件手写标记；`EChart.vue` 从实际 `option.series` 派生 `data-series-names` 和 `data-series-types`，Playwright 验证 `销售额,成本` 与 `bar,line`。

## Changed Scope

本轮直接修改：

- `erp-web/src/layouts/DefaultLayout.vue`
- `erp-web/src/components/layout/AppSidebar.vue`
- `erp-web/src/components/common/BusinessTablePage.vue`
- `erp-web/src/components/charts/EChart.vue`
- `erp-web/src/views/reports/sales.vue`
- `erp-web/e2e/visual-matrix.spec.ts`

评审后首次聚焦运行确认 12 张桌面参考已被旧语义污染。检查 expected/actual/diff 三联图后，仅重冻 12 张由合规语义修复直接影响的桌面 reference：采购、库存、应收、客户、供应商、系统用户各 `1600x900` 和 `1920x1080`。移动端、Dashboard、销售、生产和报表 reference 未改。随后删除供应商 blur 并恢复直接工具时，两张供应商桌面图仍在固定 `0.08` 内通过，因此没有第二次重冻或继续像素调参。

重冻前后 SHA-256 记录在 `task-14-fix-round-1-baseline-update.log`，审查三联图保存在：

- `task-14-fix-round-1-triage-1600x900.png`
- `task-14-fix-round-1-triage-1920x1080.png`

## Fixed Acceptance Contract

- `threshold: 0.20`
- `maxDiffPixelRatio: 0.08`
- viewport：`1600x900`、`1920x1080`、`390x844`
- `fullPage: false`
- Chrome、中文 locale、上海 timezone、light color scheme、reduced motion
- 单 worker；等待字体、loading 和稳定 ECharts canvas；禁用动画与 transition
- 无 masks；导航、KPI、筛选、表格、图表和主操作均参与验证

## RED And Focused Evidence

评审修复后的首次聚焦命令覆盖采购、库存、应收、报表、客户、供应商和系统用户：结果 `12 failed / 9 passed`。所有移动端和报表用例通过，桌面差异与恢复真实侧栏、真实菜单/激活态及财务 KPI 一致。完整输出：

- `task-14-fix-round-1-red.log`

经三联图人工检查并受控更新 12 张 reference 后，同一聚焦矩阵结果为 `21 passed (1.2m)`：

- `task-14-fix-round-1-green.log`

结构加固另做红绿验证：

- RED：报表真实系列元数据缺失；供应商计算样式为 `blur(0.47px)`，`2 failed`。
- GREEN：真实系列属性、无 blur、供应商编码和直接导出全部通过，`2 passed`。
- 日志：`task-14-fix-round-1-bounded-red.log`、`task-14-fix-round-1-bounded-green.log`。

## Final Verification

- `npm run test:e2e -- e2e/visual-matrix.spec.ts`：`Running 33 tests using 1 worker`，`33 passed (1.9m)`。
- 前 30 项：十页 x 三个固定 viewport；后 3 项：Dashboard links/charts、mobile row actions、Header keyboard/search/account。
- `npx vue-tsc --noEmit -p tsconfig.app.json`：exit `0`。
- `npm test`：`12 passed` files，`86 passed` tests。
- `npm run build`：exit `0`，`2317 modules transformed`。
- `npx playwright test -c playwright.compose.config.ts --list`：只发现 `1` 个 Compose test，未执行该测试，未连接 Compose。

原始证据：

- `task-14-fix-round-1-final-e2e.log`
- `task-14-fix-round-1-typecheck.log`
- `task-14-fix-round-1-vitest.log`
- `task-14-fix-round-1-build.log`
- `task-14-fix-round-1-compose-list.log`

## Image Audit

最终运行后重新生成并人工查看三个 actual contact sheet：

- `task-14-fix-round-1-actual-1600x900-contact-sheet.png`：`1082x1694`
- `task-14-fix-round-1-actual-1920x1080-contact-sheet.png`：`1082x1694`
- `task-14-fix-round-1-actual-390x844-contact-sheet.png`：`1059x946`

`task-14-fix-round-1-image-audit.log` 记录全部图片尺寸、PNG 签名、非空采样和 SHA-256。汇总为：

- source `10`
- reference `30`
- actual `30`
- diff `0`
- audit failures `0`

## Warnings And Limits

- Playwright 输出保留 `NO_COLOR` 被 `FORCE_COLOR` 覆盖的环境警告。
- Vite/Rollup 保留第三方 PURE 注释位置和大 chunk 警告；构建仍成功，这些不是本轮运行失败。
- 根目录和 `erp-web` 不是 Git repository；使用不可变 `pre-task-14`、`git diff --no-index`、SHA-256 和最终文件检查自审，未创建 commit。
- Mock 视觉与前端行为已验证；真实 Compose 数据、容器镜像、数据库和后端链路仍属于未执行的 Task 14 Step 10 门禁。

## Safety Confirmation

- 未运行 `npm run test:e2e:compose` 或 Compose smoke 实测。
- 未运行 Docker、Compose、MySQL、Redis、migration、DDL、镜像 rebuild、部署或远程操作。
- 未修改 Task 11 entity/migration state。
- 未启动或遗留持久服务。
