# Task 7 Fix Round 1 Scoped Re-review

## Verdict

- **Spec compliance:** APPROVED
- **Code quality:** APPROVED
- **Overall:** APPROVED
- **Open findings:** Critical 0 / Important 0 / Minor 0
- **New Critical/Important regressions:** None found

本轮严格复审原 2 个 Important 和 2 个 Minor finding。四项均已通过当前源码、fix-only diff、RED/GREEN 记录和本轮 fresh scoped verification 闭环。

## Original Findings

### 1. Permanent frontend static cache and remount/session/write staleness

**Disposition: ADDRESSED**

证据：

- `E:\erp-houtai-management-system\erp-web\src\api\adapter.ts:41` 到 `:45` 提供强类型 `dashboardTrend(range)`。
- 同文件 `:93` 到 `:109` 的 `dashboard(range)` 每次都并发请求完整 Dashboard 数据；原模块级 `realDashboardStatic` 已不存在。
- `E:\erp-houtai-management-system\erp-web\src\views\dashboard\index.vue:38` 到 `:44` 在每次 mount 调用完整 `dashboard(range)`。
- 同文件 `:45` 到 `:60` 仅在已挂载页面的 range 切换路径调用 `dashboardTrend`，并只替换 `months` 和 `salesTrend`。
- `E:\erp-houtai-management-system\erp-web\tests\dashboard.test.ts:50` 到 `:75` 断言初始完整调用只发生一次、range 切换调用 trend-only 方法。
- 同文件 `:78` 到 `:90` 断言 unmount/remount 后重新执行完整 Dashboard 调用。
- `E:\erp-houtai-management-system\erp-web\e2e\real-adapter.spec.ts:87` 到 `:112` 在真实 adapter 中证明首次进入和 SPA 返回均请求六个 Dashboard 端点，随后 12m 切换只请求趋势端点。

结论：不再存在跨导航、业务写入或 logout/login 保留静态 Dashboard 响应的模块级缓存；初次加载与范围切换的请求语义已明确分离。

### 2. One-decimal positive/negative/zero MoM presentation and neutral zero styling

**Disposition: ADDRESSED**

证据：

- `E:\erp-houtai-management-system\erp-web\src\views\dashboard\index.vue:16` 到 `:20` 集中使用 `toFixed(1)` 格式化环比，并将正、负、零拆成 up/down/flat 三种表现。
- 同文件 `:86` 使用该 helper 渲染所有 available 环比。
- 同文件 `:140` 为 flat 状态提供中性色，零值不再复用上升或下降颜色。
- `E:\erp-houtai-management-system\erp-web\tests\dashboard.test.ts:10` 到 `:13` 提供整数正值、整数负值和零值输入。
- 同文件 `:62` 到 `:67` 精确断言 `↑ 50.0%`、`↓ 50.0%`、`持平 0.0%` 及对应 up/down/flat class。

结论：一位小数和零值持平语义均已落实到用户可见输出与样式。

### 3. Runtime Mock rejection of illegal range

**Disposition: ADDRESSED**

证据：

- `E:\erp-houtai-management-system\erp-web\src\mock\service.ts:2` 复用导出的 `DashboardRange` 类型。
- 同文件 `:14` 到 `:17` 在运行时使用 6m/9m/12m allowlist，非法值直接抛错。
- 同文件 `:293` 到 `:324` 的完整 Dashboard 和 trend-only Mock 路径均经过该严格边界。
- `E:\erp-houtai-management-system\erp-web\tests\dashboard.test.ts:33` 到 `:48` 同时验证三个合法长度，并断言 `7m` 被拒绝。

结论：Mock 不再把非法 `7m` 静默解释为七个月，与真实 API 的严格范围语义一致。

### 4. Asia/Shanghai boundary, 33.3 rounding, and transactional cache invalidation coverage

**Disposition: ADDRESSED**

证据：

- `E:\erp-houtai-management-system\erp-server\src\test\java\com\example\erp\dashboard\DashboardMetricsIntegrationTest.java:69` 到 `:93` 使用 3 -> 4 断言 `33.3`，并插入 2024-08-01 数据证明 July 的 end-exclusive 边界。
- 同文件 `:213` 将 Clock 固定在 `2024-06-30T16:30:00Z`，该时刻 UTC 属于 6 月、Asia/Shanghai 属于 7 月，能够真实区分时区实现。
- 同文件 `:123` 到 `:139` 在非测试事务包裹下预热所有 Dashboard cache，通过真实 proxied `InventoryService.stockIn` 事务写入触发失效，并验证重新查询看到库存金额变化。
- 同文件 `:170` 到 `:184` 明确断言 summary、product-ratio 和 6m/9m/12m 三个 trend key 均已预热且写后全部清除。

结论：原先缺失的时区临界、非整除舍入和真实事务缓存失效覆盖均已补齐，没有直接调用切面伪造结果。

## Regression Check

未发现 Fix Round 1 引入新的 Critical 或 Important 回归：

- 固定 `dashboard(range: DashboardRange): Promise<DashboardData>` 签名保留。
- trend-only 响应只能覆盖趋势数组，不会覆盖 summary、占比、待办、单据或预警。
- Mock 的 type-only 引用不会形成运行时循环依赖；当前 `vue-tsc` 无诊断。
- 新 cache 测试使用隔离 H2、真实事务 service 和提交后失效路径，没有触碰持久化 MySQL/Redis 或远程状态。

## Fresh Scoped Verification

本轮于 2026-08-14 重新执行：

- `erp-server: mvn '-Dtest=DashboardMetricsIntegrationTest,DashboardReportContractIntegrationTest' test`：7 tests，0 failures，0 errors，BUILD SUCCESS。
- `erp-web: npm test -- --run tests/dashboard.test.ts`：4/4 passed。
- `erp-web: npx vue-tsc -b --pretty false`：通过，无诊断。
- `erp-web: npx playwright test -c playwright.real.config.ts -g 'real dashboard requests'`：隔离 H2 test profile，1/1 passed。

按 scoped re-review 要求未重复运行与四项 finding 无关的完整套件；实现者提供的 Fix Round 1 GREEN 记录另显示完整 Vitest 63/63 和 production build 通过。根目录不是 Git 仓库，未要求 commit 或 `git status`。
