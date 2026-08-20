# Task 7 Independent Review

## Verdict

- **Spec compliance:** CHANGES_REQUESTED
- **Code quality:** CHANGES_REQUESTED
- **Overall:** CHANGES_REQUESTED
- **Open findings:** Critical 0 / Important 2 / Minor 2

后端的自然月计算、严格 range、连续补零、空历史字段、参数绑定和缓存全范围清理实现本身基本符合 brief；但前端以模块级永久缓存换取“范围切换只请求趋势”，破坏了后续页面初次加载的刷新语义，并且环比展示未稳定保留一位小数、把 0 错画成上升。因此 Task 7 当前不应批准。

## Findings

### Important

#### 1. 模块级静态缓存会让 KPI、待办、最近单据等在整个 SPA 会话内无限期陈旧

位置：

- `E:\erp-houtai-management-system\erp-web\src\api\adapter.ts:23`
- `E:\erp-houtai-management-system\erp-web\src\api\adapter.ts:93`
- `E:\erp-houtai-management-system\erp-web\src\api\adapter.ts:95`
- `E:\erp-houtai-management-system\erp-web\src\api\adapter.ts:101`
- `E:\erp-houtai-management-system\erp-web\src\api\adapter.ts:104`
- `E:\erp-houtai-management-system\erp-web\src\stores\auth.ts:56`

`realDashboardStatic` 只在 JavaScript 模块首次加载时为 `null`。第一次调用后，所有后续 `dashboard(range)` 调用都只请求 `/dashboard/sales-trend`。这不只发生在范围切换，也发生在用户离开后重新进入 Dashboard、完成销售/采购/生产/库存/收款写操作后返回 Dashboard，以及退出后由另一账号重新登录时；写操作和 logout 都没有清除此变量。结果是趋势可刷新，但 summary、环形图、待办、最近单据和库存预警会一直显示旧快照，直到整页刷新。后端 Redis 的 5 分钟 TTL 和事务后清缓存无法补救，因为浏览器根本不再请求这些端点。

这也使“初次加载获取完整 Dashboard，范围切换只获取趋势”的行为依赖模块历史状态，而不是组件当前操作语义。

最小修复：删除模块级永久快照；保留固定签名 `dashboard(range: DashboardRange): Promise<DashboardData>` 负责每次页面初次加载的完整请求，另增一个强类型趋势请求方法供 `changeRange` 使用，并把返回的 `months`/`salesTrend` 合并进当前数据。若仍保留短期缓存，至少必须有明确 TTL，并在业务写入、logout/login 和重新进入页面时失效。

缺失测试：

- 首次挂载必须请求全部 Dashboard 端点；切换 range 才只能请求趋势端点。
- 离开并重新挂载 Dashboard 后必须重新请求 summary/static 端点。
- 完成一笔相关业务写入后返回 Dashboard，KPI/最近单据必须刷新。
- logout/login 后不得复用上一会话的模块快照。

当前 E2E 只覆盖一次范围切换后的请求集合：`E:\erp-houtai-management-system\erp-web\e2e\real-adapter.spec.ts:80` 到 `:97`，不能发现上述陈旧数据路径。

#### 2. 环比 UI 未保留一位小数，并把 0.0 错误呈现为“上升”

位置：

- `E:\erp-houtai-management-system\erp-web\src\views\dashboard\index.vue:67`
- `E:\erp-houtai-management-system\erp-web\tests\dashboard.test.ts:44`

后端返回 `50.0`、`0.0` 等 JSON 数字后，前端会将其解析成 JavaScript `number`；模板直接插值 `Math.abs(item.change!)` 会显示 `50%` 或 `0%`，不再保留要求的一位小数。同时 `>= 0` 分支让 `0.0` 显示为红色上箭头 `↑ 0%`，与“两期均为零时变化率为 0.0”的持平语义冲突。

最小修复：集中提供环比格式化/状态函数，使用 `Math.abs(change).toFixed(1)`；正数显示上升、负数显示下降、零显示中性 `0.0%` 或“持平 0.0%”，不要复用上升箭头和颜色。

缺失测试：使用 `50`、`-50` 和 `0` 三种 API 数值断言可见文本分别保留一位小数，并断言零值没有上升/下降样式。现有组件测试只使用 `12.5`，无法捕获整数和零值退化。

### Minor

#### 3. Mock 对非法 range 的运行时行为与真实 API 不一致

位置：

- `E:\erp-houtai-management-system\erp-web\src\mock\service.ts:287`
- `E:\erp-houtai-management-system\erp-web\src\mock\service.ts:292`
- `E:\erp-houtai-management-system\erp-web\tests\dashboard.test.ts:28`

Mock 方法虽然声明了联合类型，但运行时只是 `parseInt` 后切片；通过 JavaScript、类型断言或边界数据传入 `7m` 时会静默返回 7 个月，而真实后端返回 HTTP 400。当前测试只验证三个合法长度，没有验证严格拒绝非法值。

最小修复：复用导出的 `DashboardRange` 类型，并在 Mock 边界使用 `6m/9m/12m` allowlist 做运行时校验；非法值抛出与适配器错误处理一致的异常。增加 `7m` 拒绝测试。

#### 4. 测试没有真正锁住时区临界点、非整除舍入和缓存全范围失效

位置：

- `E:\erp-houtai-management-system\erp-server\src\test\java\com\example\erp\dashboard\DashboardMetricsIntegrationTest.java:62`
- `E:\erp-houtai-management-system\erp-server\src\test\java\com\example\erp\dashboard\DashboardMetricsIntegrationTest.java:87`
- `E:\erp-houtai-management-system\erp-server\src\test\java\com\example\erp\dashboard\DashboardMetricsIntegrationTest.java:101`
- `E:\erp-houtai-management-system\erp-server\src\test\java\com\example\erp\dashboard\DashboardMetricsIntegrationTest.java:170`

实现代码显式使用 Asia/Shanghai、HALF_UP 一位小数，并清空整个趋势 cache，静态审查未发现实现错误；但现有测试的 fixed instant 位于 UTC 和上海都属于 7 月的月中，无法证明代码使用了上海时区。50%、-50%、0%、100% 都是整除结果，也无法捕获错误 scale/rounding。测试还手工清缓存，未预热 6m/9m/12m 后通过真实事务 service 写入验证三个 key 全部失效。

最小补测：

- 将 fixed instant 放在 UTC 与 Asia/Shanghai 分属不同月份的临界点，并插入月初/月末及 `endExclusive` 当天数据。
- 增加例如 3 到 4 的变化率，断言 `33.3`。
- 预热三个 range 和 summary/product-ratio，调用真实事务写服务并断言所有相关缓存均被清除、随后查询返回新数据。

## Confirmed Compliance

- `E:\erp-houtai-management-system\erp-server\src\main\java\com\example\erp\dashboard\service\impl\DashboardServiceImpl.java:38` 到 `:47` 使用注入 Clock 计算当前/上月；销售和采购按 `order_date`，生产按 `created_at`。
- 同文件 `:174` 到 `:178` 正确实现零分母规则与 HALF_UP 一位小数。
- 同文件 `:58` 到 `:60` 对 inventory/AR/AP 返回 `null` 加 `available=false`。
- `E:\erp-houtai-management-system\erp-server\src\main\java\com\example\erp\dashboard\vo\DashboardRange.java:8` 到 `:35` 只定义 6m/9m/12m；当前 MockMvc 证据确认 7m 返回 400。
- `E:\erp-houtai-management-system\erp-server\src\main\java\com\example\erp\dashboard\service\impl\DashboardServiceImpl.java:66` 到 `:87` 以 range 值作为 cache key，使用绑定参数查询，并生成连续补零月份。
- `E:\erp-houtai-management-system\erp-server\src\main\java\com\example\erp\dashboard\DashboardCacheInvalidationAspect.java:17` 到 `:38` 清空整个趋势 cache，因此代码路径会覆盖全部 range key。
- `E:\erp-houtai-management-system\erp-web\src\api\adapter.ts:9` 和 `:93` 满足固定 adapter 类型签名。
- `E:\erp-houtai-management-system\erp-web\src\views\dashboard\index.vue:79` 使用 summary 的销售总额作为环形图中心，不再使用固定金额。

## Fresh Verification

本轮于 2026-08-14 重新执行：

- `erp-server: mvn '-Dtest=DashboardMetricsIntegrationTest,DashboardReportContractIntegrationTest' test`：6 tests，0 failures，0 errors，BUILD SUCCESS。
- `erp-web: npm test -- --run tests/dashboard.test.ts`：3/3 passed。
- `erp-web: npm run build`：`vue-tsc -b && vite build` 成功；仅有既存大 chunk advisory。
- `erp-web: npx playwright test -c playwright.real.config.ts -g 'real dashboard requests'`：隔离 H2 test profile，1/1 passed。

未运行完整 Maven、完整 Vitest 或完整 Playwright 套件。根目录不是 Git 仓库，因此未要求 commit、`git status` 或 Git diff；审查依据为指定 no-index snapshot diff 与当前源码。未执行持久化数据库、迁移、Docker、部署或远程状态操作。
