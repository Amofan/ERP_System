# ERP 持久环境闭环执行计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在已完成的前端、Mock、H2 和视觉验收基础上，分阶段完成一次性 Flyway 验证、经明确批准的持久 MySQL 回归与 V2 schema/history 闭环、源码当前态 Compose 验证，并更新最终审计证据。

**Architecture:** 保持现有 Spring Boot、Flyway、Docker Compose 和 Playwright 契约不变。先验证不接触持久卷的一次性容器，再做只读持久库前置检查；只有用户明确批准后，才执行持久 MySQL 原子测试、备份、V2 migration 或 Compose 重建。所有结果追加到现有审计台账，不覆盖 2026-08-15 的安全范围结论。

**Tech Stack:** Java 17、Maven 3.9、Spring Boot 3.5、Flyway、MySQL 8.4、Redis 7.4、Docker Compose、Vue 3、Playwright、PowerShell。

## 后续状态（2026-08-26）

本文保留 2026-08-15 的审批与安全历史，不再作为当前迁移指令。经后续明确用户批准，持久 Compose `erp` schema 已从本文记录的 V2 状态推进至 Flyway V4；常规 Compose 后端仍保持 `FLYWAY_ENABLED=false`。当前验证与风险见 `docs/audits/2026-08-26-generic-product-bom-gap-closure-verification.md`。

## Global Constraints

- 当前日期为 `2026-08-15`；所有证据写入绝对日期、命令、退出码和计数。
- 本计划不自动授予数据库、Docker、部署或远程状态权限；每个外部操作都必须先取得对应的明确确认。
- `FLYWAY_ENABLED=false` 继续作为应用、Compose 和普通 H2 测试默认值；只有 migration 执行窗口临时启用。
- 不执行 `DROP`、`TRUNCATE`、无条件 `UPDATE`、删除 volume、强制推送、部署或远程操作，除非用户对该具体动作确认。
- 不打印密码、JWT、Cookie、完整连接串、数据库 dump 内容或完整环境变量值；日志只记录变量是否设置、主机/端口/数据库名和脱敏摘要。
- `AtomicUpdateMySqlRegressionTest` 必须使用显式 `MYSQL_TEST_URL`、`MYSQL_TEST_USERNAME`、`MYSQL_TEST_PASSWORD`，并在命令结束后清理三个变量。
- 三套浏览器 E2E 串行执行：`npm run test:e2e`、`npm run test:e2e:real`、`npm run test:e2e:compose`。
- 不新增销售到应收、采购到库存、生产到库存等产品决策范围外的自动联动。
- 任一前置检查失败时停止当前任务，记录阻塞原因，不通过重试或跳过断言制造通过结果。

## Scope Map

| Area | Files / commands | Responsibility |
|---|---|---|
| Disposable migration | `erp-server/src/test/java/com/example/erp/migration/FlywayMigrationMySqlTest.java`, `erp-server/src/main/resources/db/migration/V1__baseline_schema.sql`, `V2__sales_order_item_timestamps.sql` | 验证空库、baseline/backfill 和 V2 结构，不接触当前持久卷 |
| Persistent MySQL | `erp-server/src/test/java/com/example/erp/AtomicUpdateMySqlRegressionTest.java`, `docker-compose.yml` | 明确目标后执行事务回滚回归、备份、只读 schema/history 检查和经批准 migration |
| Compose source-current | `docker-compose.yml`, `erp-web/playwright.compose.config.ts`, `erp-web/e2e/compose-smoke.spec.ts` | 验证当前工作树构建出的四服务和浏览器 smoke，不把旧镜像当成当前源代码证据 |
| Evidence | `docs/audits/2026-08-14-remediation-verification.md`, `docs/audits/2026-08-14-plan-compliance-audit.md`, `docs/audits/2026-08-14-remediation-checkpoints.md`, `docs/audits/2026-08-15-persistent-environment-closure.md` | 记录每个门禁的状态、证据、未验证项、审批和回滚信息 |

---

### Task 0: 建立审批矩阵和只读环境基线

**Files:**
- Read: `README.md`
- Read: `docs/audits/2026-08-14-remediation-verification.md`
- Read: `docker-compose.yml`
- Create: `.superpowers/sdd/2026-08-15-erp-persistent-environment-closure/task-0-preflight.log`

- [x] **Step 1: 记录当前审批状态**

建立以下六项独立状态，未获确认的项写为 `not approved`，不使用“默认允许”：

| Gate | Operation | Required confirmation |
|---|---|---|
| A | 一次性 MySQL 8.4 Testcontainers | 允许 Docker 创建临时容器 |
| B | 当前 `127.0.0.1:3306` 只读查询 | 允许读取目标库 schema/history/角色状态 |
| C | `AtomicUpdateMySqlRegressionTest` | 允许对目标库执行事务内写入并回滚 |
| D | 备份、V2 migration/DDL、history/column 验证 | 允许改变持久数据库结构和写入备份 |
| E | Compose start/recreate/rebuild 和 source-current E2E | 允许启动或替换本地容器、复用卷并运行浏览器验证 |
| F | 部署或远程状态变更 | 单独的发布确认 |

- [x] **Step 2: 检查变量是否设置但不打印值**

```powershell
$names = 'MYSQL_TEST_URL','MYSQL_TEST_USERNAME','MYSQL_TEST_PASSWORD','DB_URL','DB_USERNAME','DB_PASSWORD','JWT_SECRET'
$names | ForEach-Object {
  [pscustomobject]@{ Name = $_; Set = [bool](Get-Item "Env:$($_)" -ErrorAction SilentlyContinue) }
}
```

Expected: 只输出变量名和布尔值；若 `MYSQL_TEST_*` 已设置，在任何普通 Maven 命令前清理或暂停。

- [x] **Step 3: 校验 Compose 配置但不启动服务**

```powershell
docker compose -f docker-compose.yml config --format json | ConvertFrom-Json | Out-Null
if ($LASTEXITCODE -ne 0) { throw 'docker compose config failed' }
```

Expected: exit `0`；不执行 `up`、不创建容器、不读取密码值。

- [x] **Step 4: 写入基线**

记录 Docker 可用性、Compose 配置退出码、变量设置布尔值、六项审批状态和当前监听端口。逐服务保存 `running/stopped/absent`、container ID、image ID 和 volume mount 名称；Gate E 摘要必须说明 `up --build` 可能替换既有容器，不能自动恢复原容器身份。任何未获批准的高风险项必须在后续任务保持 `not executed`。

### Task 1: 运行一次性 Flyway 迁移验证

**Files:**
- Read: `erp-server/src/test/java/com/example/erp/migration/FlywayMigrationMySqlTest.java`
- Read: `erp-server/src/main/resources/db/migration/V1__baseline_schema.sql`
- Read: `erp-server/src/main/resources/db/migration/V2__sales_order_item_timestamps.sql`
- Create: `.superpowers/sdd/2026-08-15-erp-persistent-environment-closure/task-1-flyway.log`

- [x] **Step 1: 确认 Gate A**（2026-08-15 用户“继续”已批准一次性 Testcontainers；Docker daemon 不可用，未进入测试执行）

只有 Gate A 明确批准后执行；否则写入 `not executed: Docker/Testcontainers approval absent` 并跳到 Task 2 的审批检查。

- [x] **Step 2: 执行显式 Flyway 测试**（3/3，exit 0）

```powershell
$beforeContainers = docker ps --format '{{.ID}} {{.Image}} {{.Ports}}'
Push-Location erp-server
try {
  mvn -Dtest=FlywayMigrationMySqlTest test
  if ($LASTEXITCODE -ne 0) { throw 'FlywayMigrationMySqlTest failed' }
} finally {
  Pop-Location
}
$afterContainers = docker ps --format '{{.ID}} {{.Image}} {{.Ports}}'
```

Expected: exit `0`，Surefire 明确显示 `Tests run: 3, Failures: 0, Errors: 0, Skipped: 0`。三项覆盖：空库 V1/V2、无 history 的 V1 baseline/backfill、一次性 Compose SQL 初始化顺序。

- [x] **Step 3: 核对临时容器边界**（仅临时 localhost 随机端口，未使用 127.0.0.1:3306）

比较 Step 2 已保存的 `$beforeContainers` 与 `$afterContainers`，不记录环境变量；确认测试使用一次性 MySQL 8.4，且没有把 `127.0.0.1:3306` 的持久目标作为 JDBC 数据源。

- [x] **Step 4: 归档证据**（Docker 阻塞证据已写入 `.superpowers/sdd/2026-08-15-erp-persistent-environment-closure/task-1-flyway.log`；无当前测试结果）

保存 Surefire 摘要、Flyway 版本提示、Docker engine 信息和退出码。若 MySQL 8.4 兼容性警告仍出现，保留为风险，不通过修改版本或降低断言消除。

### Task 2: 执行持久 MySQL 原子回归

**Files:**
- Read: `erp-server/src/test/java/com/example/erp/AtomicUpdateMySqlRegressionTest.java`
- Read: `docker-compose.yml`
- Create: `.superpowers/sdd/2026-08-15-erp-persistent-environment-closure/task-2-atomic-mysql.log`

- [x] **Step 1: 确认 Gate B/C 和目标身份**（127.0.0.1:3306/erp；既有容器与 mysql_data_utf8）

确认目标仅为用户指定的开发 MySQL；显示脱敏后的 `host:port/database`，不显示用户名、密码或完整 URL。Gate C 前核对 Compose container/image/volume、端口映射，以及数据库返回的 `DATABASE()`、`@@hostname`、`@@server_uuid`：

```powershell
$mysqlContainerId = docker compose -f docker-compose.yml ps -q mysql
if (-not $mysqlContainerId) { throw 'Compose MySQL is not running' }
docker compose -f docker-compose.yml port mysql 3306
docker inspect --format '{{.Name}}|{{.Config.Image}}|{{range .Mounts}}{{.Name}}:{{.Destination}};{{end}}' $mysqlContainerId
docker compose exec -T mysql sh -lc 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -u root -N -B erp -e "SELECT DATABASE(),@@hostname,@@server_uuid;"'
```

若端口不是 `127.0.0.1:3306`、身份与 Task 0 基线不一致、目标不明确或 Gate B/C 未批准，停止。

- [x] **Step 2: 设置显式测试环境变量**（仅进程内设置，未打印值）

```powershell
$compose = docker compose -f docker-compose.yml config --format json | ConvertFrom-Json
$env:MYSQL_TEST_URL = 'jdbc:mysql://127.0.0.1:3306/erp?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&useSSL=false'
$env:MYSQL_TEST_USERNAME = $compose.services.mysql.environment.MYSQL_USER
$env:MYSQL_TEST_PASSWORD = $compose.services.mysql.environment.MYSQL_PASSWORD
```

不要回显三个变量；执行前输出变量 `Set=True` 和目标 `127.0.0.1:3306/erp` 即可。

- [x] **Step 3: 运行事务回滚测试**（3/3，exit 0，前后数据一致）

```powershell
Push-Location erp-server
try {
  mvn -Dtest=AtomicUpdateMySqlRegressionTest test
  if ($LASTEXITCODE -ne 0) { throw 'AtomicUpdateMySqlRegressionTest failed' }
} finally {
  Remove-Item Env:MYSQL_TEST_URL,Env:MYSQL_TEST_USERNAME,Env:MYSQL_TEST_PASSWORD -ErrorAction SilentlyContinue
  Pop-Location
}
```

Expected: exit `0`，明确显示 `Tests run: 3, Failures: 0, Errors: 0, Skipped: 0`。测试必须完成 `setAutoCommit(false)`、业务断言和 `rollback`，不接受 skipped。

- [x] **Step 4: 清理变量并保存结果**（三项均 Set=False）

```powershell
'MYSQL_TEST_URL','MYSQL_TEST_USERNAME','MYSQL_TEST_PASSWORD' | ForEach-Object {
  [pscustomobject]@{ Name = $_; Set = [bool](Get-Item "Env:$($_)" -ErrorAction SilentlyContinue) }
}
```

Expected: 三项均为 `Set=False`。记录测试前后连接身份摘要、Surefire 结果和变量清理结果；不要把测试账号、密码或完整 JDBC URL 写入日志。

### Task 3: 持久库只读检查、备份和 migration 影响预览

**Files:**
- Read: `docker-compose.yml`
- Read: `erp-server/src/main/resources/db/migration/V2__sales_order_item_timestamps.sql`
- Create outside repository: `$env:LOCALAPPDATA\Codex\backups\erp\2026-08-15-erp-pre-v2-<timestamp>.sql` (only after Gate D approval)
- Create: `.superpowers/sdd/2026-08-15-erp-persistent-environment-closure/task-3-persistent-preflight.log`

- [x] **Step 1: 确认 Gate B/D**（Gate B 已批准并执行；Gate D 等待具体迁移确认）

Gate B 允许只读检查；Gate D 额外允许创建本地备份。没有 Gate D 时只完成 schema/history 预览，不执行 `mysqldump` 或任何写入。

- [x] **Step 2: 读取服务和角色状态**（MySQL healthy；REPORT_VIEWER ACTIVE）

```powershell
docker compose ps
docker compose exec -T mysql sh -lc 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -u root -N -B erp -e "SELECT role_code,status FROM sys_role WHERE role_code=\"REPORT_VIEWER\";"'
```

只记录服务状态和 `REPORT_VIEWER` 的代码/状态；禁止输出密码或整行业务数据。

- [x] **Step 3: 读取 V2 前置条件和影响行数**（LEGACY_V1；7 行；history 不存在）

```powershell
docker compose exec -T mysql sh -lc 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -u root -N -B erp -e "SELECT COLUMN_NAME,IS_NULLABLE,DATA_TYPE FROM information_schema.columns WHERE table_schema=\"erp\" AND table_name=\"sales_order_item\" AND column_name IN (\"created_at\",\"updated_at\") ORDER BY ORDINAL_POSITION; SELECT COUNT(*) FROM sales_order_item; SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=\"erp\" AND table_name=\"flyway_schema_history\";"'
$historyExists = (docker compose exec -T mysql sh -lc 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -u root -N -B erp -e "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=\"erp\" AND table_name=\"flyway_schema_history\";"').Trim()
if ($LASTEXITCODE -ne 0) { throw 'history preflight failed' }
if ($historyExists -eq '1') {
  docker compose exec -T mysql sh -lc 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -u root -N -B erp -e "SELECT INSTALLED_RANK,VERSION,TYPE,SUCCESS FROM flyway_schema_history ORDER BY installed_rank;"'
}
```

记录列是否存在、当前 `sales_order_item` 行数、history 表是否存在及版本/成功状态；不记录业务行内容。按下列状态矩阵选择 Task 4 分支：

| State | Schema/history | Action |
|---|---|---|
| `LEGACY_V1` | 两列均不存在；history 不存在或只有成功 baseline V1 | 允许执行 V2 SQL |
| `SCHEMA_AHEAD_NO_HISTORY` | 两列均为 `DATETIME NOT NULL`、缺失计数为 0，但 history 不存在 | 禁止重复执行 V2；经 Gate D 单独确认后以 baseline version 2 对齐 history |
| `V2_VERIFIED` | V2 history 成功且两列/数据均符合预期 | 不执行 migration，只做验证 |
| `INCONSISTENT` | 只存在一列、列可空、存在空值、V2 failed 或 history/schema 不一致 | 标记 `BLOCKED`，不得自动 repair 或继续 |

- [x] **Step 4: 生成备份并校验文件**（32366 bytes；SHA-256 已记录；仓库外）

仅 Gate D 批准后执行：

```powershell
$backupDir = Join-Path $env:LOCALAPPDATA 'Codex\backups\erp'
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$backupPath = Join-Path $backupDir "2026-08-15-erp-pre-v2-$stamp.sql"
$partialPath = "$backupPath.partial"
New-Item -ItemType Directory -Force $backupDir | Out-Null
if ((Test-Path $backupPath) -or (Test-Path $partialPath)) { throw 'backup target already exists' }
try {
  docker compose exec -T mysql sh -lc 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysqldump --single-transaction --routines --triggers --no-tablespaces erp' > $partialPath
  if ($LASTEXITCODE -ne 0) { throw 'mysqldump failed' }
  if ((Get-Item $partialPath).Length -le 0) { throw 'backup is empty' }
  Move-Item -LiteralPath $partialPath -Destination $backupPath
} catch {
  Remove-Item -LiteralPath $partialPath -ErrorAction SilentlyContinue
  throw
}
Get-Item $backupPath | Select-Object FullName,Length,LastWriteTime
Get-FileHash -Algorithm SHA256 $backupPath | Select-Object Hash
```

Expected: 唯一文件位于仓库外、不会覆盖旧备份、存在且长度大于 `0`，并记录 SHA-256；不打印文件内容。这里是完整性基础校验，不宣称已验证恢复；实际恢复前必须另获确认并先在隔离 MySQL 验证。备份失败时不得继续 migration。

- [x] **Step 5: 计算影响和锁风险**（两次 ALTER TABLE、最多 7 行回填、metadata lock 风险）

将 V2 的三个动作记录为：给 `sales_order_item` 增加两个可空 `DATETIME` 列；按 `order_id` 从 `sales_order.created_at/updated_at` 回填；将两列改为 `NOT NULL`。把当前行数、预计表级 metadata lock、维护窗口和回滚方式写入审批摘要。

### Task 4: 经 Gate D/E 批准执行或对齐持久 V2 状态

**Files:**
- Read: `docker-compose.yml`
- Read: `erp-server/src/main/resources/db/migration/V2__sales_order_item_timestamps.sql`
- Create: `.superpowers/sdd/2026-08-15-erp-persistent-environment-closure/task-4-persistent-migration.log`
- Update: `docs/audits/2026-08-15-persistent-environment-closure.md`

- [x] **Step 1: 再次确认 Gate D/E、备份和维护窗口**（LEGACY_V1；备份已校验）

只在 Task 3 得出 `LEGACY_V1`、`SCHEMA_AHEAD_NO_HISTORY` 或 `V2_VERIFIED` 后继续；`INCONSISTENT` 立即停止。对前两种写入分支，必须确认备份文件、目标库、预计锁定范围、停止条件、恢复负责人、数据库 Gate D 和容器启动/重建 Gate E；任一项缺失都记录 `not executed`。`V2_VERIFIED` 只做只读复核。

- [x] **Step 2: 使用临时 Compose override 启用 Flyway**（首次发现旧镜像后恢复；重建当前 backend 后成功）

仅 `LEGACY_V1` 或 `SCHEMA_AHEAD_NO_HISTORY` 创建临时 override（不改默认 `docker-compose.yml`）；`V2_VERIFIED` 跳过本步。`$state` 必须来自 Task 3 的状态矩阵：

```powershell
$baselineOverride = if ($state -eq 'SCHEMA_AHEAD_NO_HISTORY') {
  '      SPRING_FLYWAY_BASELINE_VERSION: "2"'
} else {
  ''
}
$override = @"
services:
  backend:
    environment:
      FLYWAY_ENABLED: "true"
$baselineOverride
"@
[System.IO.File]::WriteAllText('.superpowers/sdd/2026-08-15-erp-persistent-environment-closure/flyway-enabled.override.yml', $override)
docker compose -f docker-compose.yml -f .superpowers/sdd/2026-08-15-erp-persistent-environment-closure/flyway-enabled.override.yml up -d --wait --wait-timeout 180 backend
if ($LASTEXITCODE -ne 0) { throw 'migration backend failed to become healthy' }
```

Expected: `LEGACY_V1` 沿用 baseline version 1 并执行 V2；`SCHEMA_AHEAD_NO_HISTORY` 以 baseline version 2 登记已验证结构，不重复执行 `ADD COLUMN`。执行器必须把 Step 2-3 放在同一个 `try` 中，并无论成功或失败都执行 Step 4 的恢复/清理 `finally`；不得把 override 合并为默认配置。

- [x] **Step 3: 核对 migration 结果**（V1/V2 success；两列 NOT NULL；空值 0）

```powershell
docker compose exec -T mysql sh -lc 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -u root -N -B erp -e "SELECT VERSION,SUCCESS FROM flyway_schema_history ORDER BY installed_rank; SELECT COLUMN_NAME,IS_NULLABLE,DATA_TYPE FROM information_schema.columns WHERE table_schema=\"erp\" AND table_name=\"sales_order_item\" AND column_name IN (\"created_at\",\"updated_at\") ORDER BY ORDINAL_POSITION; SELECT COUNT(*) FROM sales_order_item WHERE created_at IS NULL OR updated_at IS NULL;"'
```

Expected: `LEGACY_V1` 最终有成功 V2 history；`SCHEMA_AHEAD_NO_HISTORY` 最终有成功 baseline version 2；`V2_VERIFIED` 保持原 history 不变。三种成功状态都要求两列为 `DATETIME`、`NO`（即 `NOT NULL`），且缺失计数为 `0`。若任意条件不满足，停止后续 E2E，保留错误日志并进入回滚评估。

- [x] **Step 4: 验证应用健康并恢复默认开关**（FLYWAY_ENABLED=false；HTTP 200）

```powershell
docker compose ps
if ($state -eq 'V2_VERIFIED') {
  Invoke-WebRequest http://127.0.0.1:8080/actuator/health -UseBasicParsing | Select-Object StatusCode
} else {
  $overridePath = '.superpowers/sdd/2026-08-15-erp-persistent-environment-closure/flyway-enabled.override.yml'
  $restoreFailed = $false
  try {
    docker compose -f docker-compose.yml -f $overridePath logs --no-color --tail 200 backend | ForEach-Object { $_ -replace 'jdbc:mysql://\S+','[REDACTED_JDBC_URL]' -replace '(?i)(password|secret|token)(=|:)\S+','$1$2[REDACTED]' }
  } finally {
    docker compose -f docker-compose.yml up -d --no-deps --force-recreate --wait --wait-timeout 180 backend
    $restoreFailed = $LASTEXITCODE -ne 0
    if ($restoreFailed) { docker compose stop backend }
    Remove-Item -LiteralPath $overridePath -ErrorAction SilentlyContinue
  }
  if ($restoreFailed) { throw 'default backend restore failed' }
  docker compose exec -T backend printenv FLYWAY_ENABLED
  Invoke-WebRequest http://127.0.0.1:8080/actuator/health -UseBasicParsing | Select-Object StatusCode
}
```

Step 4 是强制 `finally`：即使 migration 或核对失败，也要恢复默认配置并删除临时 override。只归档脱敏后的 backend 日志摘要；只重建 backend，不停止 MySQL/Redis/frontend，也不得使用 `down -v`。恢复失败时停止 backend 并标记 `BLOCKED`；成功时 `printenv` 必须输出 `false`，health 必须为 HTTP `200`。

- [x] **Step 5: 归档持久 migration 证据**（含备份、首次停止、根因、重建和成功结果）

记录备份文件校验、migration 日志摘要、history/列定义/缺失计数、health 状态、默认开关恢复和审批记录。反向 DDL 不自动执行；任何回滚必须引用备份恢复方案并单独获批。

### Task 5: 源码当前态 Compose 验证

**Files:**
- Read: `docker-compose.yml`
- Read: `erp-web/playwright.compose.config.ts`
- Read: `erp-web/e2e/compose-smoke.spec.ts`
- Create: `.superpowers/sdd/2026-08-15-erp-persistent-environment-closure/task-5-compose.log`
- Update: `docs/audits/2026-08-15-persistent-environment-closure.md`

- [x] **Step 1: 确认 Gate E 和工作树状态**（根目录非 Git；使用文件 hash/时间戳和 image ID）

只有 Task 4 达到 `LEGACY_V1 -> V2`、`SCHEMA_AHEAD_NO_HISTORY -> baseline 2` 或既有 `V2_VERIFIED` 的成功终态后继续。记录 `git status --short`；若当前目录不是 Git checkout，则记录该事实，并使用源码文件时间戳和 manifest 标识验证对象。Gate E 未批准时不执行 `up --build`。

- [x] **Step 2: 构建并启动当前 Compose 服务**（四服务当前源码构建并健康启动）

```powershell
docker compose -f docker-compose.yml up --build -d --wait --wait-timeout 240
docker compose -f docker-compose.yml ps
```

Expected: `mysql:8.4`、`redis:7.4-alpine`、backend、frontend 均处于 running/healthy 或仓库定义的等价健康状态；不删除 volume，不使用旧镜像替代构建结果。

- [x] **Step 3: 检查服务健康和 Redis 连通性**（backend 200；Redis PONG）

```powershell
Invoke-WebRequest http://127.0.0.1:8080/actuator/health -UseBasicParsing | Select-Object StatusCode
docker compose exec -T redis redis-cli ping
```

Expected: backend health 为 HTTP `200`，Redis 输出 `PONG`；MySQL 只记录容器健康状态和端口，不输出凭据。

- [x] **Step 4: 串行运行 Compose 浏览器 smoke**（真实 Redis 缺陷修复后 1/1）

```powershell
Push-Location erp-web
try {
  npm run test:e2e:compose
  if ($LASTEXITCODE -ne 0) { throw 'Compose E2E failed' }
} finally {
  Pop-Location
}
```

Expected: 命令 exit `0`，当前配置应运行 `1` 个串行 Chromium/Chrome 测试，覆盖 10 条路由、3 个视口、控制台/API 错误、布局溢出和 canvas 像素检查；保存失败截图与 trace 路径（若有）。不得与 `test:e2e` 或 `test:e2e:real` 并行。

- [x] **Step 5: 收口本地服务但保留卷**（四个初始 stopped 服务已停止；卷保留）

根据 Task 0 的逐服务快照构造 `$newlyStartedServices`，只停止本轮从 `stopped/absent` 变为 running 的具体服务：

```powershell
if ($newlyStartedServices.Count -gt 0) {
  docker compose stop $newlyStartedServices
}
```

原本已运行的服务保持运行；`up --build` 替换过的既有容器/镜像不自动回退，作为 Gate E 的已知限制记录。不得执行无 service 参数的 `docker compose stop`，也不得执行 `docker compose down -v`。

### Task 6: 最终证据、审计和环境状态判定

**Files:**
- Read: `docs/audits/2026-08-14-remediation-verification.md`
- Read: `docs/audits/2026-08-14-plan-compliance-audit.md`
- Read: `docs/audits/2026-08-14-remediation-checkpoints.md`
- Create: `docs/audits/2026-08-15-persistent-environment-closure.md`
- Create: `docs/audits/2026-08-15-persistent-environment-manifest.json`
- Update: `docs/audits/2026-08-14-remediation-checkpoints.md`

- [x] **Step 1: 汇总门禁结果**

为 Gate A-F 逐项记录 `approved / not approved / executed / not executed / blocked`，附命令、绝对日期、退出码、测试计数、健康状态、备份校验和操作者确认；未执行项不得写成通过。

- [x] **Step 2: 更新审计与 checkpoint**

在现有 2026-08-14 审计之后追加本阶段条目，明确本计划没有重做已通过的前端、Mock、H2、视觉矩阵和 real-adapter E2E；同步剩余限制，并说明 Chapter 31 自动业务联动仍属产品决策项。

- [x] **Step 3: 生成 manifest**

manifest 至少包含：`generatedAt`、当前源码/文件时间戳摘要、各 Gate 状态、测试命令与退出码、Compose 服务摘要、migration history 摘要、备份文件元数据（路径、大小、SHA-256，不含内容）和未验证项。

- [x] **Step 4: 运行安全收口检查**

```powershell
git diff --check
rg -n "[T]ODO|[T]BD|implement [l]ater|待[补]|类似[处]理" docs/superpowers/plans/2026-08-15-erp-persistent-environment-closure.md docs/audits/2026-08-15-persistent-environment-closure.md
```

若当前目录不是 Git checkout，记录 `git diff --check` 无法执行的原因，并改用文件编码和尾随空白检查；占位词搜索必须无结果，或逐项解释为审计引用而非未完成步骤。

- [x] **Step 5: 判定最终状态**（FULL_ENVIRONMENT_VERIFIED）

只允许使用以下四种状态之一，并在报告中给出依据：

| Status | 判定 |
|---|---|
| `SAFE_SCOPE_COMPLETE_WITH_APPROVAL_GATES` | 本计划和审计已完成，但高风险门禁未全部获批或执行 |
| `PERSISTENT_DB_VERIFIED_COMPOSE_PENDING` | 持久库检查/migration 已验证，Compose Gate E 尚未执行 |
| `FULL_ENVIRONMENT_VERIFIED` | A-E 均获批且一次性、持久库、Compose 健康和 E2E 全部通过 |
| `BLOCKED` | 某个已批准动作因环境、数据或测试失败而无法安全继续 |

## Completion Criteria

- [x] 计划文件包含 Task 0-6、每步的真实文件/命令、Expected、审批门禁和停止条件。
- [x] 一次性 Flyway、持久原子回归、持久 V2 migration、Compose health/Redis/E2E 的结果均有独立证据；未执行项明确标记。
- [x] 默认 `FLYWAY_ENABLED=false` 未被永久改写；临时 override 可定位、执行后删除且不进入业务配置。
- [x] 持久 migration 若执行，必须有仓库外唯一备份、非零大小、SHA-256、history/列定义/缺失计数和应用 health 验证；未做隔离恢复时不得宣称备份已验证可恢复。
- [x] 未执行 volume 删除、远程部署、强制推送、无条件数据写入或未批准 DDL。
- [x] 审计报告、checkpoint 和 manifest 能从证据文件复核，且不含秘密、完整连接串或 dump 内容。

## Rollback and Stop Rules

- 任一 Gate 未批准：仅完成只读分析和计划记录，立即停止对应外部操作。
- 备份失败、SHA-256 无法计算、目标库身份不明、表锁风险超出窗口或 migration 前置条件不满足：停止，不执行 V2。
- V2 history 失败、列定义不符合预期、缺失计数非零或 backend health 非 200：停止后续验证；不得擅自执行反向 DDL。保留日志，等待用户决定按备份恢复或人工修复。
- Compose 构建失败、健康检查失败或 E2E 失败：保留容器日志、截图和 trace，停止扩展范围；不删除 volume，不通过切换旧镜像掩盖问题。
- 任何凭据意外进入日志：立即停止并脱敏或隔离日志文件，不复制到审计、manifest 或回复中。
- 回滚候选使用本轮生成并完成大小/hash 基础校验的备份；实际恢复前先在隔离 MySQL 验证。执行恢复、删除 volume、重新 migration 或部署都需要新的明确确认。

## Execution Options

1. **Subagent-Driven Development**：按 Task 0-6 分派边界清晰的子任务，每个子任务先回报证据，再由主 Agent 汇总并执行审批门禁。
2. **Inline Execution**：由当前 Agent 串行执行全部任务，在每个 Gate 前暂停等待对应明确确认。
