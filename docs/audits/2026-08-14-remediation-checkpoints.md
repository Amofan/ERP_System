# ERP 全量差距修复逐任务检查点

**适用计划：** `docs/superpowers/plans/2026-08-14-erp-comprehensive-remediation-v2.md`
**初始化日期：** 2026-08-14

## 记录协议

- 控制器在每个 Task 结束、下一 Task 开始前追加记录，不覆盖或重写历史记录。
- 每条记录必须包含 Task/日期/状态、实际变更文件、命令与退出/结果、未验证项、数据库审批状态和证据路径。
- 未运行、条件跳过、等待评审或等待批准的项目必须明确记录；没有文件或数据库动作时写 `None` 或 `Not applicable`。
- 不记录凭据、连接密钥、匹配行内容或数据库 dump 内容。

## Task 0 / 2026-08-14 / Complete

### Changed files

- `docs/audits/2026-08-14-remediation-baseline.md`
- `docs/audits/2026-08-14-remediation-file-manifest.txt`
- `docs/audits/2026-08-14-remediation-checkpoints.md`（安全修订时初始化并回填）

### Commands and exit/results

| Command/check | Exit/result |
|---|---|
| 初始文件清单命令 | exit 0；生成 164 条绝对路径/大小/UTC 时间记录 |
| `docker compose ps` | exit 0；backend、frontend、mysql、redis 为 Up，backend/mysql/redis healthy |
| backend actuator health | exit 0；`UP` |
| Redis `PING` | exit 0；`PONG` |
| 当前持久 MySQL 的 `REPORT_VIEWER` 只读查询 | exit 0；`REPORT_VIEWER ACTIVE` |
| 基线文档未完成标记扫描 | exit 0；无匹配 |

### Unverified items

- Task 0 未重新运行 Maven、Vitest、frontend build 或 Playwright；这些属于后续 Task 的新证据和最终门禁。
- 根目录不是 Git 仓库，因此没有 Git diff/status 证据。

### Database approval state

- Persistent MySQL read-only prerequisite check: completed.
- Persistent MySQL writes/DDL/migration: not requested and not executed.

### Evidence paths

- `docs/audits/2026-08-14-remediation-baseline.md`
- `docs/audits/2026-08-14-remediation-file-manifest.txt`

## Task 1 / 2026-08-14 / Complete

### Changed files

- `erp-server/src/main/java/com/example/erp/common/vo/LookupOptionVO.java`
- `erp-server/src/main/java/com/example/erp/common/vo/DictionaryOptionVO.java`
- `erp-server/src/main/java/com/example/erp/common/vo/PageVOMapper.java`
- `erp-server/src/test/java/com/example/erp/contract/ResponseExposureIntegrationTest.java`（由控制器在实现者派发前为 Task 1 新建）
- `erp-web/src/types/common.ts`
- `erp-web/src/types/domain.ts`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-1-report.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-1-red-proof.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-1-green-proof.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-1-review-package.md`

### Commands and exit/results

| Command/check | Exit/result |
|---|---|
| `mvn clean -Dtest=ResponseExposureIntegrationTest test`（临时移出 VO 源目录后在 `finally` 恢复） | expected non-zero；`BUILD FAILURE`，3 个编译错误均证明 `com.example.erp.common.vo` 缺失 |
| `mvn -Dtest=ResponseExposureIntegrationTest test`（恢复源目录后 fresh green） | exit 0；`Tests run: 3, Failures: 0, Errors: 0, Skipped: 0`，`BUILD SUCCESS` |
| `npx vue-tsc -b --pretty false` | exit 0；无诊断 |
| red-proof 临时目录恢复检查 | 通过；VO 源目录存在，`vo-red-proof-temp` 不存在 |

### Unverified items

- Task 1 未运行全量 Maven、frontend unit/build 或 E2E；按计划在相关后续 Task 和最终门禁运行。
- 根目录不是 Git 仓库，因此没有 Git diff/status 证据；review package 使用逐文件 no-index diff 和直接内容审阅。

### Database approval state

- Not applicable to Task 1. No persistent MySQL read/write, DDL, migration, backup, image rebuild or deployment was performed.

### Evidence paths

- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-1-report.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-1-red-proof.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-1-green-proof.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-1-review-package.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-1-fix-round-1-review.md`

## Task 2 / 2026-08-14 / Complete

### Changed files

- `erp-server/src/main/java/com/example/erp/dashboard/vo/*.java`（6 个具名 Dashboard VO）
- `erp-server/src/main/java/com/example/erp/reports/vo/*.java`（5 个具名销售报表 VO）
- `erp-server/src/main/java/com/example/erp/dashboard/controller/DashboardController.java`
- `erp-server/src/main/java/com/example/erp/dashboard/service/DashboardService.java`
- `erp-server/src/main/java/com/example/erp/dashboard/service/impl/DashboardServiceImpl.java`
- `erp-server/src/main/java/com/example/erp/reports/controller/SalesReportController.java`
- `erp-server/src/main/java/com/example/erp/reports/service/SalesReportService.java`
- `erp-server/src/main/java/com/example/erp/reports/service/impl/SalesReportServiceImpl.java`
- `erp-server/src/main/java/com/example/erp/export/ExcelExportService.java`（仅适配类型化报表明细调用方）
- `erp-server/src/test/java/com/example/erp/contract/DashboardReportContractIntegrationTest.java`
- `erp-web/src/types/dashboard.ts`
- `erp-web/src/types/reports.ts`

### Commands and exit/results

| Command/check | Exit/result |
|---|---|
| `mvn -Dtest=DashboardReportContractIntegrationTest test`（red） | exit 1；3 tests 中 2 failures，公开签名仍含 raw `Map`，且缺少 `salesMoMAvailable` |
| `mvn -Dtest=DashboardReportContractIntegrationTest test`（green） | exit 0；3/3 passed，`BUILD SUCCESS` |
| `mvn '-Dtest=DashboardReportContractIntegrationTest,ErpApiIntegrationTest' test` | exit 0；33 tests passed，0 failures/errors/skips |
| `npx vue-tsc -b --pretty false` | exit 0；无诊断 |
| Dashboard/report Controller 与 Service raw-Map 扫描 | 无匹配 |

### Unverified items

- Task 2 未运行全量 Maven、frontend unit/build 或浏览器套件；最终门禁仍需重新运行。
- Spring 集成测试输出包含既有 Mockito/JDK dynamic-agent 警告，未影响退出码和断言；本任务未修改测试代理配置。
- 根目录不是 Git 仓库，使用 no-index review package 和直接文件审阅。

### Database approval state

- Not applicable to Task 2. No persistent MySQL read/write, DDL, migration, backup, image rebuild or deployment was performed.

### Evidence paths

- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-2-brief.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-2-report.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-2-review-package.md`

## Task 3 / 2026-08-14 / Complete

### Changed files

- `erp-server/src/main/java/com/example/erp/sales/vo/SalesOrderItemVO.java`
- `erp-server/src/main/java/com/example/erp/sales/vo/SalesOrderVO.java`
- `erp-server/src/main/java/com/example/erp/sales/vo/SalesOrderVOAssembler.java`
- `erp-server/src/main/java/com/example/erp/purchase/vo/PurchaseOrderVO.java`
- `erp-server/src/main/java/com/example/erp/purchase/vo/PurchaseOrderVOAssembler.java`
- `erp-server/src/main/java/com/example/erp/inventory/vo/InventoryItemVO.java`
- `erp-server/src/main/java/com/example/erp/inventory/vo/InventoryItemVOAssembler.java`
- `erp-server/src/main/java/com/example/erp/production/vo/ProductionOrderVO.java`
- `erp-server/src/main/java/com/example/erp/production/vo/ProductionOrderVOAssembler.java`
- `erp-server/src/main/java/com/example/erp/finance/vo/ReceivableVO.java`
- `erp-server/src/main/java/com/example/erp/finance/vo/ReceivableStatisticsVO.java`
- `erp-server/src/main/java/com/example/erp/finance/vo/ReceivableVOAssembler.java`
- `erp-server/src/main/java/com/example/erp/customer/vo/CustomerVO.java`
- `erp-server/src/main/java/com/example/erp/customer/vo/CustomerVOAssembler.java`
- `erp-server/src/main/java/com/example/erp/supplier/vo/SupplierVO.java`
- `erp-server/src/main/java/com/example/erp/supplier/vo/SupplierVOAssembler.java`
- `erp-server/src/main/java/com/example/erp/system/vo/SysUserVO.java`
- `erp-server/src/main/java/com/example/erp/system/vo/SysUserVOAssembler.java`
- `erp-server/src/main/java/com/example/erp/{sales,purchase,inventory,production,finance,customer,supplier,system}/controller/*.java`
- `erp-server/src/main/java/com/example/erp/{sales,purchase,inventory,production,finance,customer,supplier,system}/service/*.java`
- `erp-server/src/main/java/com/example/erp/{sales,purchase,inventory,production,finance,customer,supplier,system}/service/impl/*.java`
- `erp-server/src/main/java/com/example/erp/sales/mapper/SalesOrderItemMapper.java`
- `erp-server/src/main/java/com/example/erp/system/mapper/SysUserMapper.java`
- `erp-server/src/main/java/com/example/erp/export/ExcelExportService.java`
- `erp-server/src/test/java/com/example/erp/contract/ResponseExposureIntegrationTest.java`
- `erp-web/src/types/domain.ts`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-3-*.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-3-*.log`

### Commands and exit/results

| Command/check | Exit/result |
|---|---|
| Initial `mvn -Dtest=ResponseExposureIntegrationTest test` RED | exit 1; 5 tests 中 2 failures，证明 Controller Entity/raw Map 暴露及用户部门标签缺失 |
| Initial GREEN contract run | exit 0; 5/5 passed |
| Fix round behavioral RED | exit 1; 6 tests 中 1 failure，用户分页因多角色 join 出现重复记录 |
| Fix round mapper API RED | exit 1; 5 个预期缺失符号，证明批量角色/权限投影 API 尚不存在 |
| Controller-side fresh `mvn -Dtest=ResponseExposureIntegrationTest test` | exit 0; 7/7 passed，0 failures/errors/skips |
| Controller-side fresh `mvn test` | exit 0; 46 tests，0 failures/errors，3 MySQL 环境门禁 skipped，43 passed |
| `npx vue-tsc -b --pretty false` | exit 0；无诊断 |
| Controller Entity/raw Map 暴露面扫描 | exit 0；无匹配 |
| 独立 Task review | 初审 4 个 Important finding；fix round 1 scoped re-review 全部 `ADDRESSED`，无新 Critical/Important breakage |

### Unverified items

- `AtomicUpdateMySqlRegressionTest` 的 3 个外部 MySQL 专项测试仍按环境门禁跳过。
- 未运行 live MySQL/Redis、容器镜像、部署或浏览器 E2E；这些属于后续任务和最终门禁。
- Maven 仍输出既有 Mockito/Byte Buddy dynamic-agent 警告，未影响退出码和断言。
- 根目录不是 Git 仓库，因此 `git diff`、`git diff --check` 和 `git status` 不适用；使用任务报告、完整文件清单、直接审阅和测试证据代替。

### Database approval state

- Persistent MySQL writes/DDL/migration: not requested, not approved, and not executed.
- Task 3 Maven 测试只使用隔离 H2；未触碰当前持久化 MySQL/Redis 或 Compose 状态。

### Evidence paths

- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-3-brief.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-3-report.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-3-red-proof.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-3-green-proof.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-3-review-package.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-3-fix-round-1-red-proof.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-3-fix-round-1-mapper-red-proof.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-3-fix-round-1-green-proof.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-3-fix-round-1-review-package.md`

## Task 4 / 2026-08-14 / Complete

### Changed files

- `erp-server/src/main/java/com/example/erp/common/validation/ActiveStatus.java`
- `erp-server/src/main/java/com/example/erp/lookup/controller/LookupController.java`
- `erp-server/src/main/java/com/example/erp/lookup/service/LookupService.java`
- `erp-server/src/main/java/com/example/erp/lookup/service/impl/LookupServiceImpl.java`
- `erp-server/src/main/java/com/example/erp/lookup/vo/ProductLookupVO.java`
- `erp-server/src/main/java/com/example/erp/common/PageQuery.java`
- `erp-server/src/main/java/com/example/erp/system/dto/SysUserRequest.java`
- `erp-server/src/main/java/com/example/erp/system/service/impl/SysUserServiceImpl.java`
- `erp-server/src/main/java/com/example/erp/reports/service/impl/SalesReportServiceImpl.java`
- `erp-server/src/test/java/com/example/erp/lookup/LookupControllerIntegrationTest.java`
- `erp-server/src/test/java/com/example/erp/ErpApiIntegrationTest.java`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-4-*.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-4-*.log`

### Commands and exit/results

| Command/check | Exit/result |
|---|---|
| Initial `mvn -Dtest=LookupControllerIntegrationTest test` RED | exit 1; 5 tests 全部失败，证明 Lookup 路由、ID 用户写入和报表 ID 筛选尚未实现 |
| Fix round `mvn -Dtest=LookupControllerIntegrationTest test` RED | exit 1; 9 tests 中 2 failures，分别证明空格分类漏数和省略 status 导致停用用户被重新启用 |
| Controller fresh `mvn -Dtest=LookupControllerIntegrationTest test` | exit 0；9/9 passed，0 failures/errors/skips |
| Controller fresh `mvn test` | exit 0；55 tests，0 failures/errors，3 个外部 MySQL 门控 skipped，52 passed |
| Controller fresh `npx vue-tsc -b --pretty false` | exit 0；无诊断 |
| Scoped re-review | 4 个初审 finding 全部 `ADDRESSED`；未发现新的 Critical/Important regression |

### Implemented behavior

- 七个 `/api/lookups/*` 路由使用明确权限矩阵、参数绑定、精确匹配优先和固定 100 条上限。
- ACTIVE 客户、供应商、角色、销售人员过滤，商品成本/可用库存/分类投影，分类去空、去重、规范化。
- 用户创建和更新使用 `departmentId`、`roleId`；部门必须存在，角色必须为 ACTIVE；失败写入事务回滚。
- 创建省略 status 默认 `ACTIVE`；更新省略 status 保留原状态。
- 报表优先按 `customerId`、`salespersonId` 精确筛选，同时保留旧名称参数兼容路径。
- Lookup 与报表统一消费 trim 后的分类值，空格分类不再静默漏数。

### Unverified items

- `AtomicUpdateMySqlRegressionTest` 的 3 个外部 MySQL 专项测试仍按环境门禁跳过。
- Lookup SQL 和事务行为仅在隔离 H2 的 MySQL 兼容模式验证，未连接当前持久 MySQL。
- 前端仍未消费动态 Lookup；该工作属于 Task 5。
- Maven 仍输出既有 Mockito/Byte Buddy dynamic-agent 警告，未影响退出码和断言。
- 根目录不是 Git 仓库，因此 `git diff`、`git diff --check` 和 `git status` 不适用。

### Database approval state

- Persistent MySQL/Redis writes, DDL, migration, Docker rebuild, deployment, and remote-state changes: not requested, not approved, and not executed.
- 本任务的数据库变更仅发生在每个测试方法隔离初始化的 H2 数据库中。

### Evidence paths

- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-4-brief.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-4-report.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-4-red-proof.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-4-review-package.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-4-fix-round-1-red.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-4-fix-round-1-green.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-4-fix-round-1-review-package.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-4-fix-round-1-review.md`

## Task 5 / 2026-08-14 / Complete

### Changed files

- `erp-web/src/api/lookups.ts`
- `erp-web/src/composables/useLookupOptions.ts`
- `erp-web/src/types/common.ts`
- `erp-web/src/views/pageConfigs.ts`
- `erp-web/src/components/common/RecordDrawer.vue`
- `erp-web/src/views/reports/sales.vue`
- `erp-web/src/mock/service.ts`
- `erp-web/src/mock/seed.ts`
- `erp-web/tests/lookups.test.ts`
- `erp-web/tests/record-drawer.test.ts`
- `erp-web/tests/use-lookup-options.test.ts`
- `erp-web/tests/sales-report.test.ts`
- `erp-web/tests/mock-service.test.ts`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-5-*.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-5-*.log`

### Commands and exit/results

| Command/check | Exit/result |
|---|---|
| Initial Task 5 RED | exit 1；静态客户 options、缺少 Mock Lookup 和缺少 `api/lookups` 被测试捕获 |
| Fix round 1 RED | exit 1；14 个相关测试中仅价格覆盖和销售人员 ID/标签一致性两项失败 |
| Fix round 2 RED | exit 1；33 个可选销售人员仅 8 个唯一姓名，精确复现兼容歧义 |
| Controller fresh affected Vitest after round 2 | exit 0；`mock-service.test.ts` 7/7 passed |
| Controller fresh full Vitest after round 2 | exit 0；6 files，19/19 passed |
| Controller fresh `npx vue-tsc -b --pretty false` | exit 0；无诊断 |
| Controller fresh `npm run build` | exit 0；构建成功，仅既有 Rollup 注释与大 chunk 警告 |
| Scoped re-review | Round 1 留 1 个 Important；Round 2 最终 `ADDRESSED`，无新 Critical/Important regression |

### Implemented behavior

- 销售客户、采购供应商、用户角色/部门及报表分类/客户/销售人员均由动态 Lookup 提供。
- 抽屉每次打开重新请求，同一次打开按 key 复用 Promise，关闭后清理；失败显示字段级“名称加载失败”和重试。
- 查看态优先 Task 3 VO 标签，不显示裸外键 ID；编辑停用引用以 disabled 本地选项回显。
- 用户表单使用 `departmentId`、`roleId`；Mock 和 real 的实体 Lookup value 为 number，分类为 string。
- 商品 Lookup 的成本仅作为信息；选择商品不会填充或覆盖销售单价，新明细必须由用户输入有效销售价。
- 报表选择客户发送 `customerId`，纯文本发送兼容 `customer`；销售人员发送 `salespersonId`，分类发送 string `category`。
- Mock Lookup 从当前业务数据动态派生并包含 `REPORT_VIEWER`；所有 ACTIVE 销售人员标签可区分，ID 与旧名称筛选语义一致。

### Unverified items

- 未运行 real/Compose E2E、浏览器截图或真实后端交互；这些在后续任务和最终门禁验证。
- 构建保留既有 Rollup PURE 注释位置与大 chunk 警告，本任务未调整打包策略。
- 根目录不是 Git 仓库，因此 `git diff`、`git diff --check` 和 `git status` 不适用；使用 pre-task 快照、no-index review package、源码扫描和测试证据替代。

### Database approval state

- Persistent MySQL/Redis writes, DDL, migration, Docker rebuild, deployment, credentials, and remote-state changes: not requested, not approved, and not executed.

### Evidence paths

- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-5-brief.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-5-report.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-5-red-proof.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-5-green-proof.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-5-review-package.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-5-fix-round-1-red.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-5-fix-round-1-green.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-5-fix-round-1-review.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-5-fix-round-2-red.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-5-fix-round-2-green.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-5-fix-round-2-review.md`

## Task 6 / 2026-08-14 / Complete

### Changed files

- `erp-web/src/utils/validation.ts`
- `erp-web/src/utils/stateMatrix.ts`
- `erp-web/src/types/common.ts`
- `erp-web/src/views/pageConfigs.ts`
- `erp-web/src/components/common/RecordDrawer.vue`
- `erp-web/src/components/common/BusinessTablePage.vue`
- `erp-web/src/mock/service.ts`
- `erp-web/tests/validation.test.ts`
- `erp-web/tests/state-matrix.test.ts`
- `erp-web/tests/business-table-page.test.ts`
- `erp-web/tests/mock-service.test.ts`
- `erp-web/tests/record-drawer.test.ts`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-6-*.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-6-*.log`

### Commands and exit/results

| Command/check | Exit/result |
|---|---|
| Initial Task 6 RED | exit 1；结构化校验、行级状态矩阵和 Mock 原子边界缺失被测试捕获 |
| Controller fresh latest targeted Vitest | exit 0；3 files，45/45 passed |
| Controller fresh scoped Task 6 Vitest | exit 0；5 files，55/55 passed |
| Controller fresh full Vitest | exit 0；8 files，59/59 passed |
| Controller fresh `npx vue-tsc -b --pretty false` | exit 0；无诊断 |
| Controller fresh `npm run build` | exit 0；构建成功，仅既有第三方 PURE 注释和大 chunk 警告 |
| Controller fresh Mock Playwright | exit 0；4/4 passed |
| Independent scoped re-review | 3 个 Important 和 2 个 Minor 全部 `ADDRESSED`；无新 Critical/Important；最终 `APPROVED` |

### Implemented behavior

- 表单使用结构化字段规则和整表提交守卫，覆盖整数数量、金额精度、折扣、电话、必填 Lookup 和跨字段日期。
- 销售、采购、生产共享唯一状态矩阵；桌面和移动端编辑、删除、工作流按钮均按行状态精确显示。
- 普通更新不能注入新状态，但允许回传未改变的 hydrated status；非法写入在 merge/commit 前失败。
- 出库上限绑定 `availableQuantity`，浏览器提交守卫在 adapter 调用前拦截超量；重复提交在 pending 期间被忽略。
- Mock 收款使用整数分运算，合法分次付款可精确结清；销售明细必须非空，非法状态、库存和付款路径保持原子不变。
- 生产状态筛选包含 `RELEASED`，并验证查询参数与 Mock 结果。

### Unverified items

- 本任务未运行 real-adapter 或 Compose E2E；按计划由后续任务串行覆盖。
- 未连接或写入当前持久 MySQL/Redis，未执行 migration/DDL、Docker rebuild、部署或远程状态修改。
- 根目录不是 Git 仓库，因此 `git diff`、`git diff --check` 和 `git status` 不适用；使用 pre-task 快照、no-index review package、源码审阅和测试证据替代。

### Database approval state

- Persistent MySQL/Redis writes, DDL, migration, Docker rebuild, deployment, credentials, and remote-state changes: not requested, not approved, and not executed.

### Evidence paths

- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-6-brief.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-6-report.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-6-red-proof.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-6-green-proof.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-6-review-package.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-6-review.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-6-fix-round-1-red.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-6-fix-round-1-green.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-6-fix-round-1-review-package.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-6-fix-round-1-review.md`

## Task 7 / 2026-08-14 / Complete

### Changed files

- `erp-server/src/main/java/com/example/erp/config/DashboardTimeConfig.java`
- `erp-server/src/main/java/com/example/erp/dashboard/vo/DashboardRange.java`
- `erp-server/src/main/java/com/example/erp/dashboard/controller/DashboardController.java`
- `erp-server/src/main/java/com/example/erp/dashboard/service/DashboardService.java`
- `erp-server/src/main/java/com/example/erp/dashboard/service/impl/DashboardServiceImpl.java`
- `erp-server/src/main/java/com/example/erp/dashboard/DashboardCacheInvalidationAspect.java`
- `erp-server/src/test/java/com/example/erp/dashboard/DashboardMetricsIntegrationTest.java`
- `erp-server/src/test/java/com/example/erp/contract/DashboardReportContractIntegrationTest.java`
- `erp-web/src/api/adapter.ts`
- `erp-web/src/mock/service.ts`
- `erp-web/src/mock/seed.ts`
- `erp-web/src/views/dashboard/index.vue`
- `erp-web/tests/dashboard.test.ts`
- `erp-web/e2e/real-adapter.spec.ts`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-7-*.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-7-*.log`

### Commands and exit/results

| Command/check | Exit/result |
|---|---|
| Initial backend RED | exit 1；3/3 failed，命中固定环比、零值规则和趋势缺月不补零 |
| Initial frontend RED | exit 1；1/2 failed，命中默认 `6m` 未传入 adapter |
| Fix Round 1 frontend RED | exit 1；2/4 failed，命中 Mock 接受 `7m` 及整数/零环比展示错误；扩展 real E2E 亦捕获 remount 陈旧缓存 |
| Controller fresh Dashboard backend suite | exit 0；7/7 passed |
| Controller fresh dashboard Vitest | exit 0；4/4 passed |
| Controller fresh full Vitest | exit 0；9 files，63/63 passed |
| Controller fresh `npx vue-tsc -b --pretty false` | exit 0；无诊断 |
| Controller fresh `npm run build` | exit 0；构建成功，仅既有第三方 PURE 注释和大 chunk 警告 |
| Controller fresh isolated real Dashboard E2E | exit 0；1/1 passed，test profile 隔离 H2，只有登录和 GET |
| Independent scoped re-review | 2 个 Important 和 2 个 Minor 全部 `ADDRESSED`；无新 Critical/Important；最终 `APPROVED` |

### Implemented behavior

- Dashboard 环比来自真实自然月数据：销售、采购按 `order_date`，生产按 `created_at`；月边界由注入 Clock 和 `Asia/Shanghai` 计算。
- 变化率保留一位小数，覆盖正负增长、上一期为零、两期为零；库存金额、应收、应付明确返回 unavailable，前端显示 `暂无环比`。
- 趋势严格只接受 `6m/9m/12m`，返回连续月份并补零；非法 `7m` 返回 HTTP 400，Mock 同样在运行时拒绝。
- 每次 Dashboard mount 都重新获取完整指标；同一页面切换范围只请求趋势，不存在跨导航、写操作或重新登录的模块级永久快照。
- 环比正负保持方向色，零值以中性 `持平 0.0%` 展示；环形图中心来自 summary 的销售总额。
- Dashboard summary、产品占比和全部趋势 range cache 在真实事务写入提交后统一失效。

### Unverified items

- 未运行全量 Maven、Mock Dashboard Playwright 或 Compose E2E；按计划在后续任务和最终门禁补充。
- 未执行视觉像素对比截图；real E2E 验证了真实 adapter 的 remount 完整请求与 range 切换请求集合。
- 根目录不是 Git 仓库，因此 `git diff`、`git diff --check` 和 `git status` 不适用；使用前后快照、no-index diff、源码审阅和测试证据替代。

### Database approval state

- 所有后端与 real-adapter 测试使用隔离 H2 `test` profile。
- Persistent MySQL/Redis writes, DDL, migration, Docker rebuild, deployment, credentials, and remote-state changes: not requested, not approved, and not executed.

### Evidence paths

- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-7-brief.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-7-report.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-7-red-proof.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-7-green-proof.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-7-review-package.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-7-review.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-7-fix-round-1-dispatch.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-7-fix-round-1-red.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-7-fix-round-1-green.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-7-fix-round-1-review-package.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-7-fix-round-1-review.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-7-fix-round-1-controller-backend.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-7-fix-round-1-controller-frontend.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-7-fix-round-1-controller-real-e2e.log`

## Task 8 / 2026-08-14 / Complete

### Changed files

- `erp-server/src/main/java/com/example/erp/reports/service/impl/SalesReportServiceImpl.java`
- `erp-server/src/main/java/com/example/erp/reports/controller/SalesReportController.java`
- `erp-server/src/main/java/com/example/erp/export/ExcelExportService.java`
- `erp-server/src/test/java/com/example/erp/reports/SalesReportIntegrationTest.java`
- `erp-web/src/api/adapter.ts`
- `erp-web/src/views/reports/sales.vue`
- `erp-web/src/mock/service.ts`
- `erp-web/src/mock/seed.ts`
- `erp-web/tests/sales-report.test.ts`
- `erp-web/tests/mock-service.test.ts`
- `erp-web/e2e/real-adapter.spec.ts`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-8-*.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-8-*.log`

### Commands and exit/results

| Command/check | Exit/result |
|---|---|
| Initial backend RED | exit 1；命中内存分页缺少参数化 `LIMIT ? OFFSET ?`，精确导出路由返回 500 |
| Initial frontend RED | exit 1；命中旧数组报表结构、缺少分页/EmptyState 和 Mock 分类/分页契约 |
| Controller fresh `mvn -Dtest=SalesReportIntegrationTest test` | exit 0；2/2 passed，隔离 H2；覆盖 105 组最后 5 条、空结果、参数化 SQL、精确路由和 105 行 XLSX |
| Controller fresh pre-fix targeted Vitest | exit 0；2 files，20/20 passed |
| Controller fresh pre-fix full Vitest | exit 0；9 files，65/65 passed |
| Controller fresh pre-fix `npx vue-tsc -b --pretty false` | exit 0；无诊断 |
| Controller fresh pre-fix `npm run build` | exit 0；构建成功，仅既有第三方 PURE 注释与大 chunk 警告 |
| Controller fresh isolated real report E2E | exit 0；4/4 passed，隔离 H2；覆盖四 KPI、筛选、精确 XLSX、EmptyState 和报表只读权限 |
| Fix Round 1 RED | exit 1；在可见第 2 页时 Mock 导出仅得到 5/15 个筛选结果 |
| Controller fresh final targeted Vitest | exit 0；2 files，21/21 passed |
| Controller fresh final full Vitest | exit 0；9 files，66/66 passed |
| Controller fresh final `npx vue-tsc -b --pretty false` | exit 0；无诊断 |
| Controller fresh final `npm run build` | exit 0；构建成功，仅既有第三方 PURE 注释与大 chunk 警告 |
| Independent task review and scoped re-review | 初审 1 Important/3 Minor；Important 在 Round 1 为 `ADDRESSED`，无新 Critical/Important，最终 `APPROVED`；新增 1 Minor 已记入 ledger |
| No-index whitespace check | 无 whitespace error；仅报告未来 Git 写入时的 LF/CRLF 转换警告 |

### Implemented behavior

- 报表后端 count 与 records 复用同一过滤分组 SQL；records 使用绑定的 `LIMIT ? OFFSET ?`，不再全量加载后由 Java 切片。
- 105 个分组在第 11 页返回 total 105 和最后 5 条；导出循环拉取全部分页并生成 105 条数据行，不保留旧 100 条上限。
- 新增受 `reports:sales:view` 保护的 `GET /api/reports/sales/export`，返回 `销售报表.xlsx`；兼容 `/api/export/reports` 保留，两个路由均调用 `ExcelExportService.export("reports", query)`。
- 前端使用固定 `SalesReportQuery` 与对象形 `SalesReportData`；只显示四张 KPI 和销售额柱/成本线，详情提供 Element Plus 分页和共享 `EmptyState`。
- 筛选与 pageSize 变化重置 page 1，翻页按当前 page/pageSize 加载；Mock 分类与库存当前分类值一致。
- Mock CSV 导出独立从第 1 页收集全部筛选结果，即使当前可见页为第 2 页也导出全部记录且不改变可见分页状态。

### Unverified items

- 本任务未运行全量 Maven；后端验证限定为 `SalesReportIntegrationTest`，全量后端门禁由 Task 15 执行。
- real-adapter fixture 只有一个报表月份；真实浏览器 page 2 由组件测试和 105 组 H2 集成测试分层证明，未写入持久业务数据扩充 fixture。
- Fix Round 1 只改变 Mock 导出分支和组件测试，未重复运行不受影响的 real report E2E；修复前最终源码态的 real report E2E 为 4/4。
- 四个 Minor 已进入 SDD ledger：SQL spy 断言强度、`@SpyBean`/警告清理、废弃 `reportData` fixture、Mock 异步导出的 loading/error 生命周期。
- 根目录不是 Git 仓库，因此 `git diff`、`git diff --check` 和 `git status` 不适用；使用前后快照、no-index diff、源码审阅和测试证据替代。

### Database approval state

- 所有后端与 real-adapter 测试使用隔离 H2 `test` profile。
- Persistent MySQL/Redis writes, DDL, migration, Docker rebuild, deployment, credentials, and remote-state changes: not requested, not approved, and not executed.

### Evidence paths

- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-8-brief.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-8-report.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-8-red-proof.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-8-green-proof.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-8-review-package.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-8-review.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-8-fix-round-1-dispatch.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-8-fix-round-1-red.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-8-fix-round-1-green.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-8-fix-round-1-review-package.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-8-fix-round-1-review.md`

## Task 9 / 2026-08-14 / Complete

### Changed files

- `erp-web/src/utils/request.ts`
- `erp-web/src/api/adapter.ts`
- `erp-web/src/mock/service.ts`
- `erp-web/src/components/common/BusinessTablePage.vue`
- `erp-web/src/views/reports/sales.vue`
- `erp-web/tests/request.test.ts`
- `erp-web/tests/export.test.ts`
- `erp-web/tests/sales-report.test.ts`
- `erp-web/e2e/real-adapter.spec.ts`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-9-*.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-9-*.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/progress.md`
- `docs/audits/2026-08-14-remediation-checkpoints.md`

### Commands and exit/results

| Command/check | Exit/result |
|---|---|
| Initial Task 9 RED | exit 1; 2 files failed, 7 tests failed because `requestBlob` and the shared full-export/busy behavior did not yet exist |
| Fix Round 1 RED | exit 1; 6/12 failed, exposing duplicate real-error notifications and replacement of the original Axios error object |
| Controller fresh `npm test -- --run tests/request.test.ts tests/export.test.ts` | exit 0; 2 files, 13/13 passed |
| Controller fresh `npm test -- --run` | exit 0; 11 files, 79/79 passed |
| Controller fresh `npx vue-tsc -b --pretty false` | exit 0; no diagnostics |
| Controller fresh `npm run build` | exit 0; 2317 modules transformed; only the existing third-party PURE-comment and large-chunk warnings |
| Controller fresh `npx playwright test -c playwright.real.config.ts -g 'download'` | exit 0; isolated-H2 real download E2E 1/1 passed |
| Independent task review and scoped re-review | Initial 1 Important/2 Minor; the Important and failure-path test Minor are `ADDRESSED`; scoped re-review `APPROVED`, Critical 0 / Important 0 / scoped Minor 0 |

### Implemented behavior

- Blob and JSON requests now use the same Axios instance, `/api` base URL, 15-second timeout, token injection, 401 cleanup, and normalized error handling.
- Real report export keeps `/api/reports/sales/export`; other modules keep `/api/export/{module}`. Mock exports use complete filtered data rather than the visible page.
- Business and report export buttons set a synchronous busy guard before the first await, suppress duplicate clicks, and recover on both success and failure.
- Real request failures have one notification owner. The original `AxiosError` object is rejected unchanged apart from its normalized message, retaining code, status, config, headers, cause, and identity.
- Mock CSV names end in `-mock.csv`; real downloads remain XLSX. The 205-row Mock regression proves export is not truncated by page size or the former 100-row boundary.

### Unverified items

- Deferred Minor: the real download E2E does not await/assert a positive file size or verify the XLSX ZIP signature. It currently proves the exact request route, suggested filename, download event, synchronous busy behavior, and one request.
- The earlier failure-path coverage Minor is addressed by rejected business/report export tests for Blob JSON, timeout, 401, and Mock/local failures.
- Full backend Maven, Compose E2E, persistent MySQL/Redis, deployment, and remote state were not part of Task 9 and were not exercised.
- The project root is not a Git repository, so `git diff`, `git diff --check`, and `git status` are not applicable; snapshot/no-index review evidence was used.

### Database approval state

- Persistent MySQL/Redis writes, DDL, migration, Docker rebuild, deployment, credentials, and remote-state changes: not requested, not approved, and not executed.
- The real-adapter download test used the isolated Spring `test` profile with H2.

### Evidence paths

- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-9-brief.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-9-report.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-9-red-proof.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-9-green-proof.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-9-review-package.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-9-review.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-9-fix-round-1-dispatch.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-9-fix-round-1-red.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-9-fix-round-1-green.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-9-fix-round-1-review-package.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-9-fix-round-1-review.md`

## Task 10 / 2026-08-15 / Complete

### Changed files

- `erp-server/src/main/java/com/example/erp/customer/dto/CustomerRequest.java`
- `erp-server/src/main/java/com/example/erp/supplier/dto/SupplierRequest.java`
- `erp-server/src/main/java/com/example/erp/system/dto/SysUserRequest.java`
- `erp-server/src/main/java/com/example/erp/customer/service/impl/CustomerServiceImpl.java`
- `erp-server/src/main/java/com/example/erp/supplier/service/impl/SupplierServiceImpl.java`
- `erp-server/src/main/java/com/example/erp/system/service/impl/SysUserServiceImpl.java`
- `erp-server/src/main/java/com/example/erp/customer/controller/CustomerController.java`
- `erp-server/src/main/java/com/example/erp/supplier/controller/SupplierController.java`
- `erp-server/src/main/java/com/example/erp/system/controller/SysUserController.java`
- `erp-server/src/main/java/com/example/erp/sales/controller/SalesOrderController.java`
- `erp-server/src/main/java/com/example/erp/purchase/controller/PurchaseOrderController.java`
- `erp-server/src/main/java/com/example/erp/production/controller/ProductionOrderController.java`
- `erp-server/src/main/java/com/example/erp/inventory/controller/InventoryController.java`
- `erp-server/src/main/java/com/example/erp/audit/AuditAction.java`
- `erp-server/src/main/java/com/example/erp/audit/AuditTargetResolver.java`
- `erp-server/src/main/java/com/example/erp/audit/AuditContext.java`
- `erp-server/src/main/java/com/example/erp/audit/AuditLogWriter.java`
- `erp-server/src/main/java/com/example/erp/audit/AuditLogFilter.java`
- `erp-server/src/main/java/com/example/erp/config/SecurityConfig.java`
- `erp-server/src/main/java/com/example/erp/common/GlobalExceptionHandler.java`
- `erp-server/src/test/java/com/example/erp/audit/AuditAndStatusIntegrationTest.java`
- `erp-server/src/test/java/com/example/erp/audit/AuditTargetResolverTest.java`
- `erp-server/src/test/java/com/example/erp/audit/AuditLogFilterTest.java`
- `erp-server/src/test/java/com/example/erp/ErpApiIntegrationTest.java`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-10-*`

### Commands and exit/results

| Command/check | Exit/result |
|---|---|
| Initial Task 10 RED `mvn -Dtest=AuditAndStatusIntegrationTest test` | exit 1; 8/8 assertions failed against the pre-Task 10 behavior |
| Initial Task 10 GREEN | exit 0; 8/8 passed on isolated H2 |
| Fix Round 1 RED `mvn '-Dtest=AuditAndStatusIntegrationTest,AuditTargetResolverTest,AuditLogFilterTest' test` | exit 1 during test compilation because the typed `AuditContext` action override did not yet exist |
| Controller fresh final Task 10 suite | exit 0; 52/52 passed (`AuditAndStatusIntegrationTest` 11, resolver 38, filter 3) |
| Existing lookup regression | exit 0; 9/9 passed |
| Affected legacy audit assertion | exit 0; 1/1 passed |
| Full isolated-H2 Maven | 113 executed; 111 passed, 2 failed, 3 MySQL-gated skipped |
| Independent review and scoped re-review | initial 3 Important/1 Minor; Fix Round 1 addressed all four; final Critical 0, Important 0, Minor 0, `APPROVED` |
| Proof-log credential scan after mechanical sanitization | zero runtime JWT, unredacted Bearer token, JSON password, or plain test-password matches |

The two full-suite failures are explicit stale Dashboard assertions outside Task 10:

- `ErpApiIntegrationTest.dashboardAndExportReturnRealData` still expects fixed `2024-06`; the rolling implementation returns `2025-12` in the isolated test clock.
- `ErpApiIntegrationTest.dashboardSalesTrendHonorsRequestedMonthCount` still sends removed range `2m`; the current contract accepts only `6m`, `9m`, and `12m`.

### Implemented behavior

- Customer, supplier, and user request DTOs validate status through typed `ActiveStatus`; create omission defaults to `ACTIVE`, while update omission preserves the stored value.
- Audit routing uses stable typed actions and structurally parsed numeric target IDs; create and inventory operations publish their returned business IDs.
- The existing user update endpoint distinguishes `user.update` from `user.role_change` through typed current/requested role IDs and a typed request-local override, without adding a public endpoint.
- Escaping downstream failures are audited with effective status 500 when the response has not already recorded an error, while the original exception is rethrown unchanged.
- Audit persistence remains `REQUIRES_NEW`; writer failures cannot replace the business response or original exception, and request-local target/action/failure state is cleared after every invocation.
- Audit details contain only structured status, exception category, and optional business code; request bodies and sensitive headers are excluded.

### Unverified items

- The repository-wide Maven suite is not green because of the two stale Dashboard assertions listed above. They must be corrected or otherwise resolved before the Task 15 full-suite gate.
- Task 10 did not run persistent MySQL/Redis, Compose, deployment, migration, or DDL verification.
- Root is not a Git repository; final review used pre/post snapshots, `git diff --no-index`, source hashes, targeted tests, and scoped independent review instead of commit/status evidence.

### Database approval state

- All Task 10 backend verification used isolated H2 `test` profile; the three MySQL-gated tests were skipped.
- Persistent MySQL/Redis writes, migration/DDL, Docker rebuild, deployment, credentials, and remote-state changes: not requested, not approved, and not executed.

### Evidence paths

- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-10-brief.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-10-report.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-10-red-proof.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-10-green-proof.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-10-review-package.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-10-review.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-10-fix-round-1-dispatch.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-10-fix-round-1-red.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-10-fix-round-1-green.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-10-fix-round-1-review-package.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-10-fix-round-1-review.md`

## Task 11 Preparation / 2026-08-15 / Complete (Steps 1-6 Only)

### Changed files

- `erp-server/pom.xml`
- `erp-server/src/main/resources/application.yml`
- `erp-server/src/test/resources/application.yml`
- `erp-server/src/main/resources/db/migration/V1__baseline_schema.sql`
- `erp-server/src/main/resources/db/migration/V2__sales_order_item_timestamps.sql`
- `erp-server/src/test/java/com/example/erp/migration/FlywayMigrationMySqlTest.java`
- `sql/schema.sql`
- `sql/data.sql`
- `docker-compose.yml`
- `.env.example`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-11-*`

`erp-server/src/main/java/com/example/erp/sales/entity/SalesOrderItem.java` and `README.md` remain unchanged in the preparation phase.

### Commands and exit/results

| Command/check | Exit/result |
|---|---|
| Initial RED `mvn -Dtest=FlywayMigrationMySqlTest test` | exit 1; 2/2 failed because V1/V2 migration resources did not exist |
| Implementer initial GREEN | exit 0; disposable MySQL migration scenarios 2/2 passed |
| Controller initial GREEN | exit 0; disposable MySQL migration scenarios 2/2 passed |
| Ordinary H2 regression | exit 0; `LookupControllerIntegrationTest` 9/9 passed with Flyway disabled |
| Initial independent review | `CHANGES_REQUESTED`; 0 Critical, 1 Important, 0 Minor because `sql/data.sql` still used the pre-V2 order-item column list |
| Fix Round 1 RED | exit 1; exact schema/permission/data initialization produced seven rows and the test found seven parent-timestamp mismatches |
| Fix Round 1 GREEN | exit 0; disposable MySQL scenarios 3/3 and H2 regression 9/9 passed |
| Fix Round 1 independent scoped re-review | `APPROVED`; Critical 0, Important 0, Minor 0 |
| `docker compose config --quiet` | exit 0; configuration parses without starting services |
| Default-off checks | main application `${FLYWAY_ENABLED:false}`, Compose literal `FLYWAY_ENABLED: "false"`, ordinary H2 `spring.flyway.enabled: false` |
| Proof-log credential scans | no disposable test password, Bearer material, JSON password, or JWT-shaped matches |
| Post-test Docker metadata | zero running containers; persistent Compose MySQL/Redis containers remained stopped |

### Implemented behavior

- Added Boot-managed `flyway-core`, `flyway-mysql`, and test-scope MySQL Testcontainers dependencies.
- Normal application, Compose, and ordinary H2 test startup keep Flyway explicitly disabled by default; baseline-on-migrate version 1 is configured for a separately approved controlled run.
- V1 captures the pre-timestamp schema without database creation/use statements, seed DML, accounts, or credentials; `sales_order_item` intentionally has no timestamps.
- V2 uses the bounded nullable-add, parent-order backfill, and final NOT NULL conversion required by the plan.
- Empty database migration proves V1 then V2, successful history, final NOT NULL columns, insertability with supplied timestamps, and `flyway.validate()`.
- Historical non-empty migration proves baseline version 1, one successful V2, exact legacy-row backfill from the parent order, and `flyway.validate()`.
- Fresh Compose initialization executes the real `schema.sql`, `permission.sql`, and `data.sql` in order in a third disposable MySQL database; all seven seeded order items exist and inherit exact parent order timestamps.
- `sql/schema.sql` now represents the post-V2 shape for new volumes; `sql/data.sql` is compatible with those NOT NULL columns.

### Unverified items and concerns

- Boot-managed Flyway 11.7.2 logs that MySQL 8.4 is newer than its latest tested MySQL version 8.1. All required exact-engine scenarios passed twice before the fix and all three passed after it; this remains an explicit reassessment item before persistent Step 8.
- The full Maven suite was not rerun in this scoped preparation task. The two stale Dashboard assertions from Task 10 remain scheduled before the Task 15 gate.
- Task 11 persistent Steps 7-10 were not executed: no backup, persistent schema/history inspection, V2 application, entity change, backend build/deploy, health check, or rollback exercise occurred.
- Task 11, `P2-04`, and source-current Compose verification are not complete from this checkpoint.

### Database approval state

- Docker Desktop was started only to provide the local Testcontainers engine; no Compose service was started and the persistent MySQL/Redis containers remained stopped.
- All database writes occurred inside disposable MySQL 8.4 Testcontainers destroyed after each test.
- Persistent MySQL/Redis writes, migration/DDL, image rebuild, deployment, backup, rollback, credentials, and remote-state changes: not approved and not executed.

### Evidence paths

- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-11-brief.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-11-preparation-dispatch.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-11-red-proof.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-11-green-proof.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-11-controller-migration.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-11-controller-h2-regression.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-11-report.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-11-preparation-review-package.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-11-preparation-review.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-11-preparation-fix-round-1-dispatch.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-11-preparation-fix-round-1-red.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-11-preparation-fix-round-1-green.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-11-preparation-fix-round-1-review-package.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-11-preparation-fix-round-1-review.md`

## Task 12 / 2026-08-15 / Complete

### Changed files

- `erp-web/src/components/layout/AppHeader.vue`
- `erp-web/src/components/layout/AppSidebar.vue`
- `erp-web/src/router/index.ts`
- `erp-web/src/stores/auth.ts`
- `erp-web/src/api/adapter.ts`
- `erp-web/src/components/common/BusinessTablePage.vue`
- `erp-web/src/components/common/RecordDrawer.vue`
- `erp-web/src/views/finance/receivables.vue`
- `erp-web/src/views/reports/sales.vue`
- `erp-web/tests/accessibility-and-busy.test.ts`
- `erp-web/e2e/visual-matrix.spec.ts`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-12-*`

### Commands and exit/results

| Command/check | Exit/result |
|---|---|
| Initial RED `npm test -- --run tests/accessibility-and-busy.test.ts` | exit 1; 4 expected failures and 3 passes |
| Controller targeted Vitest | exit 0; 7/7 passed |
| Controller Mock Playwright `visual-matrix.spec.ts -g 'names|keyboard|actions'` | exit 0; 3/3 passed using standard Vite server on port 5175 and frontend Mock adapter mode |
| Controller full Vitest | exit 0; 12 files and 86/86 tests passed |
| `npx vue-tsc --noEmit -p tsconfig.app.json` | exit 0; no diagnostics |
| `npm run build` | exit 0; 2317 modules transformed; existing PURE-annotation and chunk-size warnings remain |
| Pre/post snapshot review | 12 diff entries; 445 insertions, 88 deletions; post hashes match current scoped source |
| Independent review | `APPROVED`; Critical 0, Important 0, Minor 2 |
| Proof/diff token-like scan | no Bearer or JWT-shaped matches |

### Implemented behavior

- Header and sidebar icon controls expose stable Chinese accessible names; the browser acceptance slice exercises named controls, focus, Enter/Space paths, route search, empty notifications, account menus, and mobile row actions.
- Router and sidebar share `navigationPages`; Header search derives permission-filtered route metadata, shows title/module/path results, navigates through the router, and displays an explicit empty result without inventing backend record search.
- User menu provides profile summary, existing password-change contract, and logout. Static notification counts/content were removed and replaced with a clear empty state.
- Save, delete, status actions, export, and receivable payment set synchronous request guards before awaiting and restore them in `finally`; mutating row actions use `action:recordId` isolation.
- Receivable statistics provide fixed-height Skeleton and retryable Error states; zero sales-report details use the shared `EmptyState`.

### Unverified items and deferred minors

- The full ten-page visual matrix was not run; it remains Task 14 scope.
- Real-backend password submission was not exercised in a browser; static inspection confirms the effective request remains `/api/auth/change-password`.
- Deferred Minor: tests do not exercise the full specified Tab/Enter/Space matrix for every Header icon-only control.
- Deferred Minor: busy tests do not directly assert rejected-request retry or simultaneous actions on distinct rows, although static inspection found synchronous guards, keyed isolation, and `finally` cleanup.
- Root is not a Git repository; snapshots, source hashes, `git diff --no-index`, tests, build, and independent review replace commit/status evidence. `git diff --no-index --check` reported only LF/CRLF conversion warnings and no whitespace errors.

### Database approval state

- Task 12 used only frontend Mock tests, type checking, and production build.
- Compose, backend services, persistent MySQL/Redis, migration/DDL, Docker rebuild, deployment, credentials, and remote-state changes: not requested, not approved, and not executed.
- Task 11 persistent Steps 7-10 remain separately approval-gated.

### Evidence paths

- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-12-brief.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-12-dispatch.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-12-red-proof.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-12-green-proof.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-12-report.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-12-controller-verification.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-12-review-package.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-12-review-package.diff`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-12-review.md`

## Task 13 / 2026-08-15 / Complete

### Changed files

- `erp-web/e2e/real-adapter.spec.ts`
- `erp-web/e2e/fixtures/real-api.ts`
- `erp-web/playwright.real.config.ts`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-13-*`

`erp-server/src/test/resources/data-test.sql` was in the planned comparison scope but remained byte-for-byte unchanged with SHA-256 `93769642F606D929E9C3B8EBE6F087147CD47C4BA35FFAD61A76C83DBF76F935`.

### Commands and exit/results

| Command/check | Exit/result |
|---|---|
| Initial customer/supplier RED slice | exit 1 after reaching the real disable confirmation dialog; the original selector expected a Chinese confirmation label while the current accessible label is `OK` |
| Implementer post-investigation full real-adapter run | exit 0; 12/12 passed with one worker |
| Controller post-cleanup full real-adapter run | exit 0; 12/12 passed in 2.0 minutes |
| Initial independent review | Critical 0, Important 3, Minor 1; checkpoint rejected pending exact console attribution, complete role-menu proof, reset-context monitoring, and raw final-source output |
| Fix Round 1 targeted purchase flow | exit 0; 1/1 passed, including expected duplicate-receive 400 monitoring |
| Fix Round 1 targeted user flow first run | exit 1 because the new unscoped `首页` locator matched both sidebar and breadcrumb; no authorization behavior failure |
| Fix Round 1 targeted user flow after selector scoping | exit 0; 1/1 passed |
| Final controller `npm run test:e2e:real` | exit 0; 12/12 passed in 2.0 minutes using one worker; raw output retained |
| Final `npx vue-tsc --noEmit -p tsconfig.app.json` | exit 0; no diagnostics |
| Final scoped independent re-review | `APPROVED`; Critical 0, Important 0, Minor 0; checkpoint permitted |
| Pre/post snapshot and no-index diff | current scoped hashes match `post-task-13`; no whitespace-error output; only Windows LF/CRLF warnings |

### Implemented behavior

- Shared `loginAs`, `uniqueName`, and `monitorUnexpectedIssues` fixture behavior now supports all real-adapter flows. Expected API failures must match exactly one method/path/status response; standard browser network-console duplicates are ignored only when backed by an observed response with the same path/status.
- Customer and supplier tests cover create, edit, disable/enable with reload, referenced-delete 409 preservation, immediate dynamic Lookup visibility, detail-name resolution, and safe cleanup.
- Purchase covers create/reload, approval, receipt, duplicate-receipt rejection, and unchanged terminal state.
- Inventory covers a single structured `+3` stock-in request, exact response and reload values, `-2` stock-out, overdraw rejection with unchanged quantity, and compensation back to the isolated H2 baseline.
- Production covers create, issue, start, pause, resume, and complete; every transition reloads and asserts the exact allowed direct/workflow action set.
- Receivable covers exact 0.01 arithmetic after reload, overpayment rejection, and unchanged values on the error path.
- User coverage uses independent contexts to prove exactly one `REPORT_VIEWER` role, visible `首页`/`报表中心`, all eight non-report menu groups hidden, route-guard behavior, old-token 401 after disable, re-enable/reset, fresh-context login, monitored errors, and cleanup.
- Existing route, Dashboard, sales, report/export, empty-state, and report-viewer real-adapter flows remain in the serial suite. The sales test now fills product, quantity, unit price, and discount explicitly instead of depending on drawer defaults.

### Unverified items and remaining observations

- One earlier controller run observed inventory available quantity at `initial + 6`. The original failure did not retain request-count evidence, so the exact timing-dependent trigger cannot be reconstructed. Later investigation excluded an input value of 6, per-request backend amplification, and reused H2 state. The final regression requires exactly one `{ itemId: 1, quantity: 3 }` request plus exact response/reload values; independent review accepted this as sufficient to checkpoint without speculative production changes.
- Compose, persistent MySQL/Redis, migrations, DDL, image rebuild, deployment, and remote environments were not verified in Task 13.
- The root remains outside Git; source comparison uses pre/post snapshots, SHA-256 hashes, `git diff --no-index`, raw proof logs, and independent review.

### Database approval state

- Every Task 13 backend run used the Playwright-managed Spring Boot `test` profile with in-memory H2; generated non-reversible records were destroyed with the test process.
- Persistent MySQL/Redis writes, migration/DDL, Docker/Compose operations, image rebuild, deployment, credentials, and remote-state changes: not requested, not approved, and not executed.
- Task 11 persistent Steps 7-10 remain separately approval-gated.

### Evidence paths

- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-13-brief.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-13-dispatch.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-13-red-proof.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-13-green-proof.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-13-controller-green-proof.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-13-report.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-13-controller-verification.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-13-review-package.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-13-review-package.diff`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-13-review.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-13-review-fix-1.md`

## Task 14 / 2026-08-15 / Complete for Steps 1-9; Step 10 approval-gated

### Changed files and artifacts

- `docs/audits/visual-baseline-manifest.json`
- `erp-web/e2e/baselines/source/` (10 source crops)
- `erp-web/e2e/baselines/reference/` (30 viewport references)
- `erp-web/e2e/visual-matrix.spec.ts`
- `erp-web/e2e/compose-smoke.spec.ts`
- `erp-web/playwright.config.ts`
- `erp-web/playwright.real.config.ts`
- `erp-web/playwright.compose.config.ts`
- `erp-web/scripts/extract-prototype-baselines.ps1`
- `erp-web/src/layouts/DefaultLayout.vue`
- `erp-web/src/components/layout/AppHeader.vue`
- `erp-web/src/components/layout/AppSidebar.vue`
- `erp-web/src/components/common/BusinessTablePage.vue`
- `erp-web/src/components/charts/EChart.vue`
- `erp-web/src/assets/styles/index.css`
- `erp-web/src/mock/seed.ts`
- `erp-web/src/views/dashboard/index.vue`
- `erp-web/src/views/inventory/list.vue`
- `erp-web/src/views/reports/sales.vue`
- `erp-web/tests/sales-report.test.ts`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-14-*`

### Commands and exit/results

| Command/check | Exit/result |
|---|---|
| Initial Task 14 visual RED | meaningful screenshot failure above fixed `0.08` ratio; no infrastructure failure |
| Fix Round 1 affected 7-page matrix before reference reconciliation | 12 failed / 9 passed; failures were desktop visual deltas after restoring real navigation/KPI semantics |
| Fix Round 1 full Mock visual matrix | exit 0; 33/33 passed with one worker |
| Fix Round 1 scoped re-review | Critical 0, Important 1, Minor 2; remaining Important was the default Mock report view overriding adapter data |
| Fix Round 2 adapter-data regression RED | exit 1; 1 failed / 3 passed; page showed fixed `1,234,567` instead of adapter `987,654` |
| Fix Round 2 targeted GREEN | exit 0; sales-report tests 4/4 passed; report viewports 3/3 passed |
| Final `npm run test:e2e -- e2e/visual-matrix.spec.ts` | exit 0; 33/33 passed in 2.0 minutes |
| Final `npm test` | exit 0; 12 files and 87/87 tests passed |
| Final `npx vue-tsc --noEmit -p tsconfig.app.json` | exit 0; no diagnostics |
| Final `npm run build` | exit 0; 2317 modules transformed; existing PURE-annotation and chunk-size warnings remain |
| Final image audit | source 10, reference 30, actual 30, diff 0, PNG/size failures 0 |
| Final source snapshot | `post-task-14-fix-round-2`; manifest covers 67 current Task 14 files/artifacts |

### Implemented behavior

- Established deterministic source crops, desktop normalized references, reviewed mobile regression goldens, fixed viewports, threshold `0.20`, maximum diff ratio `0.08`, viewport capture, and single-worker execution.
- Desktop navigation keeps all ten valid destinations visible and highlights the real current route; purchase no longer hides the sidebar and inventory no longer fakes the production active state.
- Receivable KPI summary remains visible; supplier filters/export remain directly available; no page-level blur is used to imitate the low-resolution prototype.
- Sales reports preserve the required sales bar plus cost line and always render adapter-returned KPI, trend, category, and detail data. Category legend percentages are calculated from category amounts rather than appending `%` to raw amounts.
- Structural checks cover required landmarks, navigation semantics, the receivable summary, report series metadata, supplier core controls, overflow/clipping, selected control overlap, browser errors, and painted canvases where present.

### Accepted limits and unverified items

- The source prototype is a low-resolution desktop overview. Desktop references are deterministic normalized crops; mobile references are reviewed responsive goldens, not independent mobile-prototype 1:1 proof.
- Accepted Minor for this stage: canvas sampling and selected control-overlap checks are useful regression guards but not a formal proof for every possible visual overlap or blank rendering case.
- Task 14 Step 10 Compose smoke was not executed. No claim is made about source-current Compose images or dynamic real-data visual structure.
- The project root is not a Git repository; comparison uses immutable snapshots, SHA-256 manifests, `git diff --no-index`, direct source review, and fresh test logs.

### Database approval state

- Task 14 Steps 1-9 used frontend Mock data, local Playwright/Vite, unit tests, type checking, build, and image inspection only.
- Compose, Docker rebuild, persistent MySQL/Redis writes, migration/DDL, deployment, credentials, remote state, and Task 11 persistent Steps 7-10: not approved and not executed.

### Evidence paths

- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-14-brief.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-14-report.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-14-fix-round-1-report.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-14-fix-round-1-re-review.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-14-fix-round-2-report.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-14-fix-round-2-red.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-14-fix-round-2-final-e2e.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-14-fix-round-2-full-vitest.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-14-fix-round-2-final-typecheck.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-14-fix-round-2-final-build.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-14-fix-round-2-image-audit.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/post-task-14-fix-round-2/`

## Task 15 / 2026-08-15 / Safe scope complete; approval gates open

### Changed files and artifacts

- `README.md`
- `erp-server/src/test/java/com/example/erp/ErpApiIntegrationTest.java`
- `erp-server/src/test/java/com/example/erp/migration/FlywayMigrationMySqlTest.java`
- `erp-web/e2e/real-adapter.spec.ts`
- `docs/audits/2026-08-14-plan-compliance-audit.md`
- `docs/audits/2026-08-14-remediation-verification.md`
- `docs/audits/2026-08-14-remediation-final-file-manifest.txt`
- `docs/audits/2026-08-14-remediation-checkpoints.md`
- `docs/superpowers/plans/2026-08-14-erp-comprehensive-remediation-v2.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-15-report.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/pre-task-15/`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/post-task-15-safe/`

### Commands and exit/results

| Command/check | Exit/result |
|---|---|
| Dashboard stale assertion RED | exit 1; 30 tests, 2 expected failures |
| Dashboard targeted GREEN | exit 0; 30/30 |
| Initial ordinary `mvn test` | exit 1; exposed missing Flyway opt-in, 3 Testcontainers Docker-environment errors, no container started |
| Final ordinary `mvn test` | exit 0; 116 tests, 0 failures/errors, 6 gated skips |
| `npm test` | exit 0; 12 files, 87/87 |
| `npx vue-tsc --noEmit -p tsconfig.app.json` | exit 0; no diagnostics |
| `npm run build` | exit 0; 2317 modules; existing PURE and large-chunk warnings |
| `npm run test:e2e` | exit 0; 37/37, including 30 visual viewport cases |
| Initial `npm run test:e2e:real` | exit 1; 3 passed, 1 stale KPI-format assertion failed, 8 not run |
| Targeted real report E2E | exit 0; 1/1 |
| Final `npm run test:e2e:real` | exit 0; 12/12 |
| Bounded placeholder/hard-code/secret scans | exit 0; 0 placeholders, 0 known hard-codes, 27 candidates reviewed, 0 real secrets |
| Snapshot/manifests and `git diff --no-index` | exit 0; root remains non-Git; no commit |

### Unverified items and concerns

- Persistent `AtomicUpdateMySqlRegressionTest` was not run.
- Fresh Docker/Testcontainers `FlywayMigrationMySqlTest` was not run; Task 11 historical disposable result remains 3/3.
- `npm run test:e2e:compose`, Compose service health, backend Compose health and Redis PING were not run.
- Persistent V2 migration/history/columns/row counts, Task 11 Steps 7-10, image rebuild, deployment and remote state remain unverified.
- First ordinary Maven run attempted Testcontainers Docker discovery before the new opt-in condition, found no valid engine and started no container. No MySQL connection or write occurred.

### Database approval state

- `MYSQL_TEST_URL`, `MYSQL_TEST_USERNAME` and `MYSQL_TEST_PASSWORD` were confirmed unset before ordinary Maven.
- `FLYWAY_ENABLED=false` remains the application/Compose default.
- Persistent MySQL/Redis access, writes, DDL, migration, Docker/Compose, deployment and remote operations were not approved and were not executed.

### Evidence paths

- `docs/audits/2026-08-14-remediation-verification.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-15-report.md`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-15-dashboard-stale-red.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-15-dashboard-stale-green.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-15-maven-green.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-15-vitest.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-15-typecheck.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-15-build.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-15-e2e-mock.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-15-e2e-real-green.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-15-scan-final.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-15-scan-final-summary.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-15-no-index.diff`

## Persistent Environment Closure / 2026-08-15 / FULL_ENVIRONMENT_VERIFIED

### Commands and results

| Command/check | Result |
|---|---|
| Disposable Flyway MySQL | 3/3 passed |
| Persistent atomic MySQL | 3/3 passed; rollback values unchanged |
| Backup | 32366 bytes; SHA-256 `839AB4E3064AEC1D72C9CF2C98C8FCACD880231F5FF69C2D7290D270FEC55B98` |
| Persistent V2 | baseline V1 and SQL V2 successful; columns NOT NULL; null count 0 |
| Source-current Compose | four services verified; backend 200; Redis PONG |
| Redis cache regression | two targeted tests passed after real Compose failures reproduced |
| Compose browser smoke | 1/1 passed |
| Final Maven | 118 tests; 0 failures/errors; 6 separately covered gate skips |
| Environment restoration | four initially stopped services stopped again; named volumes preserved |

### Evidence paths

- `docs/audits/2026-08-15-persistent-environment-closure.md`
- `docs/audits/2026-08-15-persistent-environment-manifest.json`
- `.superpowers/sdd/2026-08-15-erp-persistent-environment-closure/task-0-preflight.log`
- `.superpowers/sdd/2026-08-15-erp-persistent-environment-closure/task-1-flyway.log`
- `.superpowers/sdd/2026-08-15-erp-persistent-environment-closure/task-2-atomic-mysql.log`
- `.superpowers/sdd/2026-08-15-erp-persistent-environment-closure/task-3-persistent-preflight.log`
- `.superpowers/sdd/2026-08-15-erp-persistent-environment-closure/task-4-persistent-migration.log`
- `.superpowers/sdd/2026-08-15-erp-persistent-environment-closure/task-5-compose.log`

### Remaining limits

- Gate F deployment and remote state changes were not approved or executed.
- The backup has integrity metadata but no isolated restore exercise.
- Chapter 31 automatic business linkage remains pending product rules.

## Fact Closure Addendum / 2026-08-27 (early snapshot)

本附录只记录当前事实，不改写上方 2026-08-14/15 的历史执行窗口：

| Command/check | Exit/result |
|---|---|
| `mvn test` | exit 0；143 tests，0 failures，0 errors，8 skipped |
| `npm test` | exit 0；19 files，132 tests passed |
| `npx vue-tsc --noEmit -p tsconfig.app.json` | exit 0；无诊断 |
| `npm run build` | exit 0；2341 modules transformed；既有 PURE/大 chunk 警告 |
| `npm run test:e2e -- e2e/visual-matrix.spec.ts` | exit 0；33 passed |
| `npm run test:e2e:real` | exit 0；14 passed，0 failed，0 skipped |

当前 Docker/Testcontainers 与持久 Compose 只读/冒烟证据见 `docs/audits/2026-08-27-erp-total-plan-code-line-audit.md`。在本附录对应的较早时段，`AtomicUpdateMySqlRegressionTest` 尚未运行，仍须本轮单独批准；不得将本附录理解为总计划全部完成。

**后续覆盖（2026-08-27）：** 在取得单独明确批准后，`AtomicUpdateMySqlRegressionTest` 针对持久 Compose MySQL 通过 3/3；测试写入均在事务内回滚，且 `MYSQL_TEST_*` 环境变量已清理。该后续结果不改写本附录的早期快照，当前汇总以同文件后续检查点和 `docs/audits/2026-08-27-erp-total-plan-code-line-audit.md` 为准。

## Full-Plan Gap-Closure Checkpoint / 2026-08-27

本追加检查点不改写历史勾选，仅登记新计划的当前证据：

- Task 1：302-entry current manifest、130 条逐步追踪矩阵、P1/P2 严格边界已完成。
- Task 2：VO 最小字段、产品/BOM additive 字段和 `passwordHash` 排除契约已通过 8/8。
- Task 3：Dashboard 上海时区边界、300.0/33.3 HALF_UP、双零和 6m/9m/12m 缓存失效已通过 6/6；Dashboard Vitest 4/4。
- Task 4：持久 Flyway 当前 V1-V4、备份大小/SHA-256、列定义、业务行数、健康和 Flyway-off 启动已只读复核；原始 forward/entity-release/rollback 链与隔离恢复仍不可复核。
- Task 5：Compose 结构 smoke 12/12，覆盖 36 route/viewports 并生成 36 张截图；移动端不要求侧栏可见；该证据不是动态真实数据像素基线。
- Task 6：最终全量门禁已在 2026-08-27 重新执行，当前总计划仍保持“业务主体已实现；严格总计划证据仍有部分缺口”。

## Current Status Pointer / 2026-08-28

This ledger preserves historical checkpoint headings and result text. In
particular, its `FULL_ENVIRONMENT_VERIFIED` heading describes only the
2026-08-15 execution window. It is not a present-tense closure assertion.
For current completion, evidence boundaries, and remaining approval-gated
work, use `docs/audits/2026-08-28-total-plan-literal-audit.md` and
`docs/audits/2026-08-28-current-status-pointer.md`.
