# ERP 总计划逐字审计缺口收口 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use `superpowers:subagent-driven-development` (recommended) or `superpowers:executing-plans` to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 收口 2026-08-14 ERP 总计划逐字核对后仍为“部分完成/无法验证”的证据缺口，不重做已经有代码与测试证据覆盖的业务功能。

**Architecture:** 保留当前 Spring Boot、MyBatis-Plus、Flyway、Vue 3、Mock/real/Compose 三套验收架构。先固化当前事实矩阵，再补齐严格契约与 Dashboard 边界测试，随后以只读方式重建持久 Flyway 发布证据；涉及持久 MySQL 写入、DDL、回滚或镜像部署的步骤全部单独设审批门禁。Compose 视觉只对动态真实数据做结构/可视性断言，固定阈值像素回归继续由 Mock 基线承担，除非产品明确要求真实数据像素基线。

**Tech Stack:** Java 17、Spring Boot 3.5.9、MyBatis-Plus、MySQL 8.4、Flyway、Vue 3、TypeScript、Vitest、Playwright、Docker Compose、PowerShell、Markdown。

## Global Constraints

- 不批量勾选或改写 `docs/superpowers/plans/2026-08-14-erp-comprehensive-remediation-v2.md` 的历史复选框；当前事实只写入新审计和本计划引用的附录。
- 不删除、覆盖或重建 `mysql_data_utf8`、Redis volume 或任何测试产物；禁止 `docker compose down -v`、`docker system prune`、`DROP`、`TRUNCATE` 和无条件批量 DML。
- 不执行持久 MySQL migration、DDL、备份恢复、回滚、`docker compose up --build` 或远程部署，除非对应步骤先展示 SQL、影响范围、备份与回滚方案并获得本轮单独明确批准。
- `npm run test:e2e:compose` 允许按 `AGENTS.md` 执行，但必须记录登录造成的 `last_login_at`、`updated_at` 和 `auth.login` 审计副作用；它不是零写入检查。
- 不输出或写入密码、JWT、Cookie、连接字符串或 `MYSQL_TEST_*` 变量值；报告只记录变量已清理。
- 所有新增测试必须先覆盖失败或边界，再实现最小修改；不得通过放宽断言、跳过测试或删除测试制造通过。
- 计划完成前运行 `git diff --check`（适用时）、目标测试和文档扫描；根目录不是 Git checkout 时只记录文件清单和命令结果。

---

### Task 1: 建立当前事实基线与逐项审计矩阵

**Files:**
- Create: `docs/audits/2026-08-27-erp-total-plan-current-file-manifest.txt`
- Create: `docs/audits/2026-08-27-erp-total-plan-fact-matrix.md`
- Modify: `docs/audits/2026-08-27-erp-total-plan-code-line-audit.md`
- Modify: `docs/superpowers/plans/2026-08-27-erp-total-plan-fact-closure.md`

**Produces:** 一份可逐行定位的 Task 0-15、P1-01 至 P2-07、42 章状态矩阵，明确区分代码实现、测试通过、运行验证、仅历史证据、部分完成、无法验证和产品明确不实施。

- [x] **Step 1: 生成当前只读文件和环境快照**

运行：

```powershell
$root = Get-Location
Get-ChildItem -Recurse -File docs,erp-server/src,erp-web/src,erp-web/e2e,sql |
  Where-Object { $_.FullName -notmatch '[\\/](node_modules|target|dist|test-results|playwright-report|artifacts|coverage)[\\/]' } |
  Sort-Object FullName |
  ForEach-Object { '{0}`t{1}`t{2:o}' -f $_.FullName,$_.Length,$_.LastWriteTimeUtc } |
  Set-Content -Encoding utf8 docs/audits/2026-08-27-erp-total-plan-current-file-manifest.txt

docker compose ps
Invoke-RestMethod http://127.0.0.1:8080/actuator/health
docker compose exec -T redis redis-cli ping
```

Expected: 生成当前清单；服务状态、`UP` 和 `PONG` 只记录输出摘要，不记录凭据。若服务不可用，记录精确错误并停止环境相关步骤。

- [x] **Step 2: 把每个总计划 Step 映射到事实状态**

在 `2026-08-27-erp-total-plan-fact-matrix.md` 为每个 Task 建立表格，至少包含：总计划行号、原文要求、代码路径、测试路径/命令、当前证据日期、状态、缺口根因、下一动作。Task 0、3、7、11、14、15 必须分别列出“已实现”与“证据不足”两列，不能用单一 `Complete` 覆盖。

- [x] **Step 3: 记录 42 章的当前边界**

引用 `docs/audits/2026-08-14-plan-compliance-audit.md` 的 39 个 Complete、2 个 Reasonable deviation 和 Chapter 31 产品待决；补充说明该报告的历史日期与 2026-08-27 当前状态不等价。Chapter 19、37、39、42 必须链接到当前 V1-V4、Compose 和原子回归证据；Chapter 31 保持“不实施，等待产品规则”。

- [x] **Step 4: 验证审计文档自身无伪完成**

运行：

```powershell
rg -n '部分完成|无法验证|未复验|历史|产品待决|P1-09|P2-04|P2-07|Task 0|Task 11|Task 14|Task 15' docs/audits/2026-08-27-erp-total-plan-fact-matrix.md docs/audits/2026-08-27-erp-total-plan-code-line-audit.md
git diff --check
```

Expected: 审计中不存在把未验证的持久发布顺序、回滚演练或 Compose 像素基线写成通过的表述。

**Task 1 execution status (2026-08-27):** Complete within the read-only/documentation scope. The current manifest, Compose/health/Redis summary, Task 0-15/P1/P2 matrix, and 42-chapter boundary are recorded in `docs/audits/2026-08-27-erp-total-plan-fact-matrix.md`. This status does not change the strict partial verdicts for Task 0, Task 3, Task 7, Task 11/P2-04, Task 14/P1-09, or Task 15/P2-07.

### Task 2: 固化 VO 的最小契约与兼容扩展规则

**Files:**
- Modify: `erp-server/src/test/java/com/example/erp/contract/ResponseExposureIntegrationTest.java`
- Modify: `erp-server/src/main/java/com/example/erp/inventory/vo/InventoryItemVO.java`
- Modify: `erp-server/src/main/java/com/example/erp/sales/vo/SalesOrderItemVO.java`
- Modify: `erp-web/src/types/domain.ts`
- Modify: `docs/audits/2026-08-27-erp-total-plan-fact-matrix.md`

**Interfaces:**
- Required fields remain those listed in the total plan's `Complete VO field contract`.
- Product/BOM compatibility fields (`itemType`, `modelCode`, `seriesName`, `material`, `color`, `imageUrl`, `rowVersion` and corresponding snapshots) are additive and must not remove or rename any required field.

- [x] **Step 1: 写最小字段集与敏感字段回归**

在 `ResponseExposureIntegrationTest` 增加反射或 JSON 树断言：每个计划 VO 的 required fields 存在；`SysUserVO` 不存在 `passwordHash`；销售、采购、应收详情分别存在名称标签；新增字段只允许追加，不得替代 required field。

- [x] **Step 2: 运行契约测试确认当前基线**

运行：

```powershell
cd erp-server
mvn "-Dtest=ResponseExposureIntegrationTest" test
```

Expected: 当前代码通过；若字段缺失，先修正对应 assembler/mapper，再继续下一步。

- [x] **Step 3: 同步前端类型与审计规则**

在 `erp-web/src/types/domain.ts` 保持 required 字段的 camelCase 类型和 nullable 语义，并为产品/BOM 增量字段写出明确类型。审计矩阵将 Task 3 标记为“required contract complete; additive extension documented”，不再把计划外兼容字段误报为缺陷。

- [x] **Step 4: 运行后端和类型回归**

```powershell
cd erp-server
mvn test
cd ../erp-web
npx vue-tsc --noEmit -p tsconfig.app.json
```

Expected: exit 0；报告记录实际测试数、跳过项和类型检查结果。

**Task 2 execution status (2026-08-27):** Complete. Required VO fields, sensitive-field exclusion, labels, additive Product/BOM fields, frontend types, backend contract tests, full Maven tests, and Vue type checking are recorded in the current audit matrix.

### Task 3: 补齐 Dashboard 跨时区与缓存全键边界证据

**Files:**
- Modify: `erp-server/src/test/java/com/example/erp/dashboard/DashboardMetricsIntegrationTest.java`
- Modify: `erp-server/src/main/java/com/example/erp/config/DashboardTimeConfig.java`（仅当测试证明 Bean 时区未固定）
- Modify: `docs/audits/2026-08-27-erp-total-plan-fact-matrix.md`

- [x] **Step 1: 增加上海自然月临界点测试**

为固定 `Clock` 增加两个独立场景：`2024-06-30T15:59:59Z` 应属于上海 2024-06，`2024-06-30T16:00:00Z` 应属于上海 2024-07。每个场景都断言 summary 当前月/上月和 trend 月份序列，不读取执行机器系统时间。

- [x] **Step 2: 增加非整除百分比和两期为零测试**

断言 `1 -> 4` 得到 `300.0`、`3 -> 4` 得到 `33.3`（HALF_UP），两期为零得到 `0.0`，且没有历史来源的库存/应收/应付 MoM 为 `null` 且 `available=false`。

- [x] **Step 3: 增加所有 DashboardRange 缓存失效断言**

预热 `dashboard-summary`、`dashboard-product-ratio` 和 `dashboard-sales-trend` 的 `6m`、`9m`、`12m` 键，执行一次事务性库存写入，提交后逐键断言全部清空；随后重新读取 summary 断言金额变化可见。

- [x] **Step 4: 运行定向测试与 Dashboard 前端测试**

```powershell
cd erp-server
mvn "-Dtest=DashboardMetricsIntegrationTest" test
cd ../erp-web
npm test -- --run tests/dashboard.test.ts
```

Expected: 所有边界通过；若必须修改生产代码，只允许修复时区、缓存 key 或序列化根因，不改变既有 API 契约。

**Task 3 execution status (2026-08-27):** Complete. Shanghai month-boundary, percentage rounding/zero-state, all `DashboardRange` cache-key invalidation, focused backend tests, and Dashboard frontend tests passed; no persistent MySQL or Docker write is implied.

### Task 4: 重建持久 Flyway 发布顺序的可复核证据

**Files:**
- Modify: `docs/audits/2026-08-27-erp-total-plan-fact-matrix.md`
- Modify: `docs/audits/2026-08-27-erp-total-plan-code-line-audit.md`
- Modify: `docs/audits/2026-08-27-persistent-flyway-read-only-verification.md`
- Modify: `docs/audits/2026-08-15-persistent-environment-closure.md`
- Modify: `docs/audits/2026-08-15-persistent-environment-manifest.json`
- Create: `docs/audits/2026-08-28-flyway-release-rollback-rehearsal.ps1` and its JSON/Compose health evidence

**Approval gate:** 当前持久库已在 V4。任何新的 DDL、migration、回滚、备份恢复或镜像部署必须先展示影响、备份、精确 SQL、回滚和服务状态变化，并取得本轮单独明确批准。本任务默认只读核验既有产物，不重放 V2/V3/V4。

- [x] **Step 1: 核对已有备份元数据，不读取敏感内容**

运行：

```powershell
$manifest = Get-Content docs/audits/2026-08-15-persistent-environment-manifest.json -Raw -Encoding UTF8 | ConvertFrom-Json
$backup = Get-Item -LiteralPath $manifest.backup.path -ErrorAction Stop
if ($backup.Length -ne [int64]$manifest.backup.size) { throw '备份大小与 manifest 不一致' }
if ((Get-FileHash -Algorithm SHA256 -LiteralPath $backup.FullName).Hash -ne $manifest.backup.sha256) { throw '备份 SHA-256 与 manifest 不一致' }
"backup metadata verified; bytes=$($backup.Length); hash=match"
```

Expected: 只输出大小和 hash 是否匹配，不输出备份内容、账号或连接信息。若外部备份不存在，记录“历史备份不可复核”，不得执行恢复替代。

- [x] **Step 2: 建立 forward/实体发布顺序时间线**

从 `docs/audits/2026-08-15-persistent-environment-closure.md`、`docs/audits/2026-08-26-generic-product-bom-gap-closure-verification.md`、Docker image 元数据和文件 manifest 提取日期、命令、镜像内容检查、Flyway history 检查、实体部署和 health/E2E 结果。每一项必须标注“直接日志”“报告摘要”或“仅间接推断”。

- [x] **Step 3: 对缺失链路生成不执行的复核脚本**

为 V1-V4 当前状态生成只读 SQL 和命令清单，包含 `flyway_schema_history`、`sales_order_item` 两列 nullable、业务行数、后端健康和镜像启动配置。脚本只允许 `SELECT`、`docker inspect`、`docker compose ps` 和日志读取；不得设置 `FLYWAY_ENABLED=true`。

- [x] **Step 4: 仅在单独批准后补做 forward/rollback 或部署演练**

如果用户另行批准持久 DDL/回滚/部署，执行前重新展示：目标 schema、当前 history、业务行数、备份路径与校验、精确 SQL、锁影响、停止/恢复的镜像、回滚方案和验证 SQL。每次改变 Compose 状态前后运行 `docker compose ps`。未获批准时，本 Task 结论保持“代码和当前 V4 状态已验证，原计划 Step 7-10 证据链部分缺失”。本轮已于 2026-08-28 获得单独授权，并按该门禁完成隔离演练和持久 V4 no-op 发布核验。

**Task 4 execution status (2026-08-28):** Steps 1–4 are complete within the approved scope. The new rehearsal evidence is in `docs/audits/2026-08-28-flyway-release-rollback-rehearsal.json`: an isolated pre-V2 backup was imported, the current backend image applied V1–V4 and started successfully, a separate V2-target run passed bounded rollback invariants, and a fresh isolated restore reproduced the pre-V2 schema. The persistent Compose backend was stopped and restored around a Flyway-enabled V4 no-op startup; history and stable business counts were unchanged, and the normal backend returned healthy with `FLYWAY_ENABLED=false`. This is a reproducible rehearsal of the release/rollback safety path, not a reconstruction of the original historical console-log timestamps or proof of the exact historical entity-image ordering.

### Task 5: 完成 Compose 当前源代码结构验收并明确视觉边界

**Files:**
- Modify: `erp-web/e2e/compose-smoke.spec.ts`
- Create: `erp-web/e2e/compose-structure-manifest.ts`
- Modify: `erp-web/playwright.compose.config.ts`
- Modify: `docs/audits/2026-08-27-erp-total-plan-fact-matrix.md`

- [x] **Step 1: 固定 12 路由 x 3 视口的结构清单**

将路由、landmark、关键图表/表格选择器集中到 `compose-structure-manifest.ts`，覆盖 `/dashboard`、销售、采购、库存、产品、生产、BOM、应收、报表、客户、供应商和用户 12 个当前路由。清单必须显式记录 1600x900、1920x1080、390x844。

- [x] **Step 2: 扩展 Compose smoke 的截图与结构断言**

每个路由/视口保存稳定的当前截图到 `artifacts/compose-structure/`，并断言 app shell、header、sidebar、landmark、无横向溢出、无 pageerror、无 API 4xx/5xx；动态数据不使用 `toHaveScreenshot` 像素阈值。

- [x] **Step 3: 运行 Compose 结构验收**

```powershell
cd erp-web
npm run test:e2e:compose
```

Expected: 12 路由 x 3 视口全部通过；登录副作用写入审计，但不执行业务创建/修改/删除或 migration。服务状态改变前后记录 `docker compose ps`。

- [x] **Step 4: 写清 Mock 像素与 Compose 结构的边界**

在审计中记录：P1-09 的固定阈值像素证据由 Mock 30 视口 `visual-matrix.spec.ts` 提供；Task 14 Step 10 的真实 Compose 证据由 12 路由 x 3 视口结构 smoke 提供。只有在用户明确要求真实数据像素基线时，才另建动态数据基线，不得把当前 smoke 误标为像素对比。

**Task 5 execution status (2026-08-27):** Complete. The centralized 12-route x 3-viewport manifest, structural assertions, 36 screenshots, and Mock-pixel versus Compose-structure boundary are recorded; login-only audit side effects are disclosed.

### Task 6: 最终文档收口与复核门禁

**Files:**
- Modify: `docs/audits/2026-08-27-erp-total-plan-code-line-audit.md`
- Modify: `docs/audits/2026-08-27-erp-total-plan-fact-matrix.md`
- Modify: `docs/audits/2026-08-14-plan-compliance-audit.md`
- Modify: `docs/audits/2026-08-14-remediation-verification.md`
- Modify: `docs/audits/2026-08-14-remediation-checkpoints.md`
- Modify: `README.md`（仅在事实或授权措辞仍不一致时）

- [x] **Step 1: 合并当前测试证据，不覆盖历史日期**

记录本轮实际运行的 `mvn test`、`FlywayMigrationMySqlTest`、`AtomicUpdateMySqlRegressionTest`、`npm test`、`vue-tsc`、`npm run build`、Mock visual、real E2E 和 Compose smoke 的退出码/计数；历史 2026-08-14/15/26 结果保留原日期并链接当前附录。

- [x] **Step 2: 输出 P1/P2 和 Task 状态结论**

在结论中明确：P1-01 至 P1-08 完成；P1-09 在 Mock 像素和 Compose 结构两层分别说明；P2-01 至 P2-03、P2-05、P2-06 完成；P2-04 在缺失发布顺序/回滚证据前保持部分/无法验证；P2-07 只有在 README、历史报告和当前矩阵一致后才关闭。

- [x] **Step 3: 做占位、敏感信息和空白检查**

```powershell
$forbidden = ('TO' + 'DO|TB' + 'D|implement later|待补|未完成但已完成')
$auditFiles = Get-ChildItem docs/audits -Filter '2026-08-27*' -File | Select-Object -ExpandProperty FullName
rg -n $forbidden $auditFiles
git diff --check
git status --short
```

Expected: 新计划不含实现占位词或模糊“补齐”措辞；历史报告中的环境完成标记必须带日期边界；不输出秘密。

**Task 6 Step 3 status (2026-08-28):** Complete. The bounded placeholder scan returned zero, the reviewed source signature candidate was a redaction-test fixture rather than a credential, trailing-whitespace checks returned zero, and `git diff --check` exited 0.

- [x] **Step 4: 生成交付摘要**

交付摘要必须包含：已完成项、部分完成项、无法验证项、产品明确不实施项、未重新运行的命令、是否生成本计划、持久数据库安全门禁和下一步执行入口。只有所有要求均有当前证据或明确批准偏离时，才允许使用“总计划收口完成”。

**Task 6 execution status (2026-08-28):** Complete as a documented strict-boundary delivery. The safe verification matrix was freshly rerun (backend 146/0/0/8, frontend 132/132, typecheck/build, Mock visual 33/33, isolated-H2 real E2E 14/14, and authorized Compose structure 12/12); current evidence, P1/P2 conclusions, safety gates, unrerun commands, product-decision exclusion, and remaining unverified historical/visual evidence are recorded in the audit, matrix, progress ledger, and delivery response. The persistent MySQL atomic regression was not rerun without current-turn approval. The phrase “总计划收口完成” is intentionally not used.

## Completion Criteria

- Task 0-15、P1/P2 和 42 章都有当前矩阵；历史复选框不再被当作当前完成率。
- VO 的 required fields、敏感字段隔离和产品/BOM additive extension 有自动化契约证据。
- Dashboard 有上海时区临界点、百分比边界和所有 range cache key 的回归证据。
- 持久 Flyway 当前 V4 状态、备份元数据和实体发布顺序分别标注直接证据/间接证据/缺失证据；未批准的 DDL、回滚和部署不执行。
- Compose 12 路由 x 3 视口结构验收与 Mock 30 视口像素验收边界清晰。
- 最终文档不把历史快照、登录副作用、一次性 MySQL 测试或结构 smoke 误写成零写入、像素基线或无条件总计划完成。
