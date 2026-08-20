# Task 13 Implementer Report

## Status

`DONE_WITH_CONCERNS`

Task 13 已在 2026-08-15 完成。新增 real-adapter E2E 仅使用 Playwright 启动的 Spring Boot `test` profile、内存 H2 和 Vite real-e2e 服务；未启动或访问 Compose、Docker、MySQL、Redis、migration、DDL、部署或远程状态。

## Changed Files

- `erp-web/e2e/real-adapter.spec.ts`
  - 将既有登录和异常监控切换到共享 fixture。
  - 补全客户/供应商、采购、库存、生产、应收、用户及动态 Lookup 的真实浏览器流程。
  - 修正既有销售流程，使商品、数量、单价和折扣均由测试显式输入，避免依赖空白抽屉的隐式默认值。
- `erp-web/e2e/fixtures/real-api.ts`（新增）
  - 提供 `loginAs`、`monitorUnexpectedIssues`、`uniqueName`。
  - 预期 API 错误只允许在单次断言窗口内按 method/path/status 精确豁免；未匹配或额外的 4xx/5xx 仍记为异常。
- `erp-web/playwright.real.config.ts`
  - 单测试超时从 45 秒提高到 90 秒；继续保持 `workers: 1`、`fullyParallel: false`，suite 本身继续使用 serial mode。
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-13-red-proof.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-13-green-proof.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-13-report.md`

`erp-server/src/test/resources/data-test.sql` 未修改；它与 `pre-task-13` 的 SHA-256 完全一致。现有隔离 H2 种子已经提供被引用客户、被引用供应商、可用库存、未结应收、部门、单角色和权限数据，不需要扩大或扭曲 fixture。

## RED Evidence

Command:

```powershell
cd erp-web
npx playwright test -c playwright.real.config.ts -g 'real customer and supplier'
```

Result: `1 failed`。新增客户/供应商真实流程已进入停用确认框，因测试最初按中文按钮名定位，而当前 Element Plus 消息框的可访问名称为 `OK`，用例超时失败。该行为级失败证明新流程确实执行到真实 UI/API，而不是过滤参数或基础设施错误。完整输出保存在 `task-13-red-proof.log`。

修复仅调整测试选择器并继续使用可访问角色定位，没有修改生产代码。

## Business Coverage

### Customer, Supplier, and Dynamic Lookup

- 分别通过 UI 新增唯一名称的客户和供应商。
- 刷新后确认记录存在；编辑联系人和地址并在详情抽屉确认保存值。
- 分别停用、刷新验证、启用、刷新验证。
- 对种子中已被业务单据引用的客户和供应商发起真实 DELETE：精确断言 `409`、业务文案，以及后续 GET 仍能读取原记录。
- 新建记录后立即打开销售/采购订单抽屉，确认无需重新构建即可出现在动态 options。
- 查看既有销售/采购订单详情，确认显示客户/供应商名称而不是数值 ID。

### Purchase

- UI 新增采购单，保存后刷新并按后端生成的订单号定位。
- `PENDING_REVIEW` 审核后刷新为 `PENDING_RECEIVE`，收货后刷新为 `RECEIVED`。
- 对同一订单第二次收货，精确断言预期 `400` 和“当前状态不能收货”；随后 GET 仍为 `RECEIVED`。

### Inventory

- 读取初始可用库存，通过 UI 入库 3、刷新并确认精确增加 3。
- 通过 UI 出库 2、刷新并确认相对初始值精确增加 1。
- 发起超过可用库存的真实出库请求，精确断言预期 `400` 和业务文案；再次 GET 确认数量不变。
- 测试结束前通过已有出库 API 补偿 1，恢复初始可用库存。

### Production

- UI 新增唯一产品名的生产订单。
- 每一步均刷新并检查状态以及唯一允许的按钮集合：待下达 -> 已下达 -> 生产中 -> 已暂停 -> 生产中 -> 已完成。
- 完成态只保留查看，编辑、删除和工作流动作全部隐藏。

### Receivable

- 从真实列表选择未收金额至少 1 的应收记录。
- UI 登记收款 0.01，刷新后确认 `receivedAmount` 精确增加 0.01、`outstandingAmount` 精确减少 0.01。
- 发起超额收款，精确断言预期 `400` 和业务文案；随后 GET 确认两项金额均不变。

### User, Role, Status, and Password Reset

- 使用两个独立 browser context：管理员 context 和新用户 context。
- 管理员通过 UI 创建唯一用户；响应断言角色数组严格等于单个 `REPORT_VIEWER`。
- 新用户登录后只看到 Dashboard/报表导航；访问用户管理被路由守卫送回 Dashboard，报表页面可用。
- 管理员停用用户后，用户旧 token 的下一次真实报表 API 请求精确返回 `401`，证明 token 已失效。
- 管理员重新启用并重置凭据；第三个全新 context 使用重置后的默认凭据登录成功，并看到报表导航。

## Isolation and Cleanup

- `test.describe.configure({ mode: 'serial' })` 保持不变；Playwright 配置保持单 worker。
- 客户、供应商、生产产品、用户名使用时间戳和随机短后缀；采购备注也使用唯一值，订单号由真实后端生成。
- 动态 Lookup 客户和供应商通过现有 DELETE API 清理。
- 库存通过现有库存动作 API 恢复基线。
- 新建用户通过现有 DELETE API 清理。
- 已收货采购单、已完成生产单和 0.01 应收变更没有安全反向业务动作，按要求由本次 H2 test profile 进程退出整体销毁。
- 未执行任何持久数据库写入。

## Issue Monitor

- 每个新增流程均收集 `pageerror`、console error 和意外 API 4xx/5xx。
- 重复收货、超额出库、超额收款、引用删除和旧 token 失效均使用 method/path/status 精确的短时断言窗口。
- 所有最终测试的 `monitor.assertClean()` 均通过；没有未豁免的 page error、console error 或 API 错误。

## GREEN Evidence

Final command:

```powershell
cd erp-web
npm run test:e2e:real
```

Result: `12 passed (2.0m)`，`Running 12 tests using 1 worker`。完整输出保存在 `task-13-green-proof.log`。

Additional verification:

```powershell
cd erp-web
npx vue-tsc --noEmit -p tsconfig.app.json
```

Result: exit code `0`，无类型错误。

Snapshot/diff checks:

- `git diff --no-index --check` 对修改的 spec、config 和新增 fixture 无空白错误。
- 根目录按调度说明不是 Git 仓库，因此未执行 commit，也没有用普通 `git status` 声称仓库状态。
- `data-test.sql` 未变化，因此按调度要求无需额外后端 compile/test；最终 real-adapter GREEN 已实际启动并验证同一 H2 test profile。

## Production Gaps and Remaining Risk

- 未发现需要越过计划文件范围修复的生产代码缺陷。
- 唯一全量回归调整是既有销售 E2E 显式填写真实商品定价数据；生产行为未改变。
- GREEN 输出仅包含 Node/Playwright 关于 `NO_COLOR` 与 `FORCE_COLOR` 的环境警告，不影响测试结果，也不包含凭据、token、cookie 或密码 payload。
- 未验证 Compose、持久 MySQL/Redis、migration、镜像、部署或远程环境；这些均明确在 Task 13 范围外且未触碰。

## Controller Verification Follow-up: Inventory +6 Investigation

### Failure Being Investigated

主控在一个端口预检为空、全新 isolated-H2 进程的完整运行中观察到：库存初始 `availableQuantity=40`，UI 入库输入 3 后最终 GET 返回 46，而期望为 43。实现者此前也曾观察到一次同形态失败，因此不能把它归为旧进程或持久数据库污染。

后端数据流检查确认 `InventoryItemMapper.increaseStock` 单次执行严格为 `available_quantity = available_quantity + #{quantity}`，`InventoryServiceImpl.stockIn` 也只调用一次 mapper。由 40 -> 46 的算术结果可确定：失败运行发生了额外一次 `+3` 写入；它不可能由 mapper 的单次 SQL 自行放大。

### Diagnostic Instrumentation and Scoped Test Hardening

位置：`erp-web/e2e/real-adapter.spec.ts` 的 `real inventory workflow changes exact available stock and rejects overdraw` 用例（当前从约第 431 行开始）。

新增的测试级观测/断言：

- 记录所有 `POST /api/inventory/stock-in` 的原始 request body。
- 记录提交前 input-number 的实际 DOM 值。
- 解析并记录 stock-in 响应的 `quantity` 和 `availableQuantity`。
- 刷新后同时断言总库存和可用库存的精确增量。
- 精确断言 UI 路径只出现一个 body 为 `{"itemId":1,"quantity":3}` 的 POST。
- 恢复基线后，用 direct API 执行同量 `+3/-3` 对照并断言返回基线。

没有修改任何生产文件。这个 scoped fix 不吞掉 +6；若重复写再次发生，它会在 request-count/body 断言处留下直接证据。

### Reproduction Results

Command（连续运行两次，每次均由 Playwright 启动新的 test-profile H2）：

```powershell
cd erp-web
npx playwright test -c playwright.real.config.ts -g 'real inventory workflow'
```

Run 1: `1 passed (7.5s test, 33.0s total startup/run)`。诊断结果：

- initial: `quantity=45`, `availableQuantity=40`
- submitted input: `3`
- stock-in request count: `1`
- exact body: `{"itemId":1,"quantity":3}`
- response: `quantity=48`, `availableQuantity=43`
- reload GET: `quantity=48`, `availableQuantity=43`
- direct API `+3/-3`: `43 -> 40`

Run 2: `1 passed (7.9s test, 33.3s total startup/run)`，请求次数、body、响应和最终数量与 Run 1 完全一致。

### Root-cause Conclusion and Concern

已证明的根因类别是“失败运行中存在第二次 stock-in 写入”，并已排除以下假设：

- UI input-number 实际提交 6：两次观测均为 DOM 值 3、body quantity 3。
- 单个后端请求把 3 放大成 6：响应和 direct API 对照均严格增加 3。
- H2 初始种子或前序持久状态错误：每次独立运行初始均为 40，端口退出后无监听。

尚未证明的是额外写入的精确触发者。原 +6 失败发生时测试没有请求计数，无法事后区分重复 UI POST 与同进程中的其他写入来源；加入观测后，两次 isolated slice 和一次 full suite 均未再次触发。因此该问题仍具有时序依赖，状态降为 `DONE_WITH_CONCERNS`，等待主控使用保留的诊断断言独立复验。

### Amended Final Evidence

Final full command:

```powershell
cd erp-web
npm run test:e2e:real
```

Result: `12 passed (2.1m)`，单 worker。库存诊断在同一 full run 中记录一个 body=3 的 POST、响应/刷新后 `40 -> 43`，direct API 对照回到 40。

Evidence path: `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-13-green-proof.log`

Evidence timestamp: `2026-08-15 13:03:14 +08:00`（文件 LastWriteTime）。该文件仅包含最终通过的 full run。

Fresh type verification:

```powershell
cd erp-web
npx vue-tsc --noEmit -p tsconfig.app.json
```

Result: exit code `0`，无输出、无类型错误；执行完成时间为 `2026-08-15 13:04 +08:00`，记录于本报告。

服务退出验证：`2026-08-15 13:04 +08:00` 检查 18080/5174 均无监听。调查期间未使用 Compose、Docker、MySQL、Redis、migration、DDL、部署或远程状态。
