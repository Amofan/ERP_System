### Task 7: 将 Dashboard 假数据替换为真实、可解释指标

**Files:**
- Modify: `erp-server/src/main/java/com/example/erp/dashboard/vo/DashboardSummaryVO.java`
- Create: `erp-server/src/main/java/com/example/erp/dashboard/vo/DashboardRange.java`
- Modify: `erp-server/src/main/java/com/example/erp/dashboard/DashboardCacheInvalidationAspect.java`
- Modify: `erp-server/src/main/java/com/example/erp/dashboard/controller/DashboardController.java`
- Modify: `erp-server/src/main/java/com/example/erp/dashboard/service/DashboardService.java`
- Modify: `erp-server/src/main/java/com/example/erp/dashboard/service/impl/DashboardServiceImpl.java`
- Create: `erp-server/src/test/java/com/example/erp/dashboard/DashboardMetricsIntegrationTest.java`
- Modify: `erp-web/src/views/dashboard/index.vue`
- Modify: `erp-web/src/api/adapter.ts`
- Create: `erp-web/tests/dashboard.test.ts`
- Extend: `erp-web/e2e/real-adapter.spec.ts`

**Metric rules:**

- 销售环比：本自然月销售订单金额与上一自然月比较。
- 采购环比：本自然月采购订单金额与上一自然月比较。
- 生产环比：本自然月创建的生产订单数量与上一自然月比较。
- 变化率：`(current - previous) / previous * 100`，保留 1 位小数。
- previous 和 current 都为 0 时返回 `0.0` 且 available 为 true；previous 为 0、current 大于 0 时返回 `100.0`。
- 库存金额、应收、应付没有历史快照，返回 `null` 且 available 为 false，界面显示 `暂无环比`，不得编造百分比。
- 趋势 range 只允许 `6m/9m/12m`，返回连续月份，缺失月份补 0。
- 所有自然月边界使用注入的 `Clock` 与 `ZoneId.of("Asia/Shanghai")` 计算；测试不得依赖执行机器当前日期。

前端 adapter 签名固定为：

```ts
export type DashboardRange = '6m' | '9m' | '12m'
dashboard(range: DashboardRange): Promise<DashboardData>
```

- [ ] **Step 1: 写当前月/上月失败测试**

在事务测试中插入跨月销售、采购、生产记录，覆盖正增长、负增长、上一期为零、两期为零和无历史来源指标。

- [ ] **Step 2: 写范围和补零失败测试**

请求 `6m/9m/12m` 分别断言记录数精确等于 6/9/12，月份连续；请求 `7m` 返回 HTTP 400，而不是静默接受。

- [ ] **Step 3: 运行失败测试**

```powershell
cd erp-server
mvn -Dtest=DashboardMetricsIntegrationTest test
```

Expected: FAIL，当前环比为固定数值，range 允许任意 1-24m 且不补零。

- [ ] **Step 4: 实现日期边界和变化率**

使用 `Clock` 注入或测试可控的当前日期，避免依赖测试运行当天；查询参数绑定 `startInclusive/endExclusive`，不在 SQL 中硬编码 2024 日期。

- [ ] **Step 5: 实现严格 range 枚举**

Controller 使用本任务创建的 `DashboardRange` enum；Jackson 只接受 `6m/9m/12m` 对应值，Service 生成月份序列，再合并 JDBC 聚合结果。

- [ ] **Step 6: 绑定前端范围和中心金额**

Dashboard 默认 `6m`，选项 `近6个月/近9个月/近12个月`；切换后只重新请求趋势。环形图中心使用 summary 的 `salesOrderAmount`，不得保留 `1,234,567` 常量。

- [ ] **Step 7: 写组件失败/成功测试**

断言 unavailable 显示 `暂无环比`，range 切换发送 `12m`，中心 formatter 使用接口销售总额，loading/error 状态不消失。

- [ ] **Step 8: 验证 Dashboard**

```powershell
cd erp-server
mvn -Dtest=DashboardMetricsIntegrationTest test
cd ../erp-web
npm test -- --run tests/dashboard.test.ts
npx playwright test -c playwright.real.config.ts -g 'dashboard'
```

Expected: PASS；源码中不再存在六个固定 MoM 数字和固定中心金额。
