# ERP 总计划事实收口与可重复验收 Implementation Plan

> **面向智能执行器：** 必须使用 `superpowers:executing-plans` 或同等的逐任务审查流程。步骤使用复选框（`- [ ]`）追踪；不得把历史绿测或文档描述当作本轮运行通过证据。

**目标：** 收口 2026-08-14 ERP 总计划在文档时态、Testcontainers 可用性和受控持久环境验收上的剩余缺口，使实际完成状态可被新执行器重复判断。

**架构：** 不重做已经由当前代码和安全验证覆盖的业务功能。先将总计划与 README 的状态改为可追溯的当前事实，再恢复一次性 MySQL 的 Docker/Testcontainers 验证，最后仅在用户明确批准后执行会改变持久 Compose 状态的两项验收。所有历史计划保留日期事实，不追填无法证明的红阶段复选框。

**技术栈：** Markdown、PowerShell、Docker Desktop/Testcontainers、Maven、Vitest、Playwright、Docker Compose。

## 全局约束

- 不修改 Java/TypeScript 业务行为、Flyway SQL、Docker Compose 配置、依赖或数据库数据，除非后续验证先证明存在独立代码缺陷并得到新的实施任务。
- 不执行 migration、DDL、备份恢复、`docker compose up --build`、卷操作、提交、推送或部署。
- 项目 `AGENTS.md` 已授权自行启动 Docker Desktop、使用 Docker Compose 和运行 `npm run test:e2e:compose`。该冒烟会登录持久系统，并更新管理员 `last_login_at`、`updated_at`、新增一条 `auth.login` 审计；不得扩展为业务数据写入或 migration。`AtomicUpdateMySqlRegressionTest` 会对持久 MySQL 在事务中写入后回滚，运行前仍须取得用户本轮明确批准。
- 计划与审计只记录命令、退出码、测试数量和脱敏状态，不记录数据库密码、JWT、cookie、连接字符串或备份内容。
- 总计划是历史实施记录。不得为了“全勾选”而倒填 113 个历史步骤；以状态注记、逐任务矩阵和本轮命令证据表达完成度。

---

### Task 1：建立总计划最终状态矩阵

**Files:**
- Create: `docs/audits/2026-08-27-erp-total-plan-code-line-audit.md`
- Modify: `docs/superpowers/plans/2026-08-14-erp-comprehensive-remediation-v2.md`
- Modify: `docs/superpowers/plans/2026-08-26-runtime-documentation-truth-closure.md`

**Produces:**
- 一份以 Task 0-15、P1/P2、当前代码和本轮命令为单位的事实矩阵。
- 总计划顶部的明确生命周期说明：历史计划、业务主体已实现、剩余活动门禁仅为文档真实性、Docker/Testcontainers 和经授权的持久环境复验。

- [x] **Step 1：确认审计矩阵覆盖全部总计划任务**

运行：

```powershell
$audit = 'docs/audits/2026-08-27-erp-total-plan-code-line-audit.md'
0..15 | ForEach-Object {
  if (-not (Select-String -Path $audit -Pattern "\| $_ \|" -Quiet)) {
    throw "Task $_ is missing from the audit matrix"
  }
}
Select-String -Path $audit -Pattern 'P1-01|P1-09|P2-01|P2-07'
```

Expected: Task 0 至 Task 15 与 P1/P2 边界均可定位。

- [x] **Step 2：更新总计划顶部状态，不回填历史复选框**

在总计划现有“文档状态”提示下追加中文状态块，内容必须表达：

```text
当前事实状态（2026-08-27）：Task 1-10、Task 12-14 的业务代码已由当前源码和本轮安全测试覆盖；Task 11 的一次性 MySQL 专项已在 Docker Desktop/Testcontainers 可用后通过；Task 15 的 Compose 冒烟已按项目授权完成，持久 MySQL 原子回归已在本轮获得单独批准并通过。历史复选框保留原实施记录，不作为当前待办或完成率。
当前审计：docs/audits/2026-08-27-erp-total-plan-code-line-audit.md。
当前收口计划：docs/superpowers/plans/2026-08-27-erp-total-plan-fact-closure.md。
```

- [x] **Step 3：标记旧运行文档收口计划的替代关系**

在 `2026-08-26-runtime-documentation-truth-closure.md` 的标题下增加一行：其文档修改任务由本计划的 Task 2 接管，原因是本计划额外纳入 Docker daemon 预检、当轮专项测试结果与持久验收门禁。

- [x] **Step 4：验证计划状态可检索且无伪完成**

运行：

```powershell
rg -n '当前事实状态|历史复选框|2026-08-27-erp-total-plan-code-line-audit|2026-08-27-erp-total-plan-fact-closure' docs/superpowers/plans/2026-08-14-erp-comprehensive-remediation-v2.md
rg -n 'Task 0|Task 15|P2-07|Testcontainers|Compose' docs/audits/2026-08-27-erp-total-plan-code-line-audit.md
```

Expected: 总计划不会再被误读为未开始的活动待办，且没有将未运行的专项描述为通过。

### Task 2：修正当前运行文档的 Flyway 与 Compose 事实

**Files:**
- Modify: `README.md`
- Modify: `docs/audits/2026-08-14-remediation-verification.md`
- Modify: `docs/audits/2026-08-15-persistent-environment-closure.md`
- Modify: `docs/audits/2026-08-26-generic-product-bom-gap-closure-verification.md`

**Produces:**
- README 的“当前状态”与持久 Compose `flyway_schema_history` 的成功版本 1、2、3、4 一致。
- 历史报告保留原日期证据，但读者能找到明确的当前状态和 Compose 登录副作用。

- [x] **Step 1：先做无写入 Flyway/服务状态快照**

Docker Desktop 可用后运行：

```powershell
docker compose ps
Invoke-RestMethod http://127.0.0.1:8080/actuator/health
docker compose exec -T redis redis-cli ping
docker compose exec -T mysql sh -lc 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql --protocol=socket -uroot -N -B erp -e "SELECT version, success FROM flyway_schema_history ORDER BY installed_rank;"'
```

Expected: 服务状态、health、Redis 和成功 migration 版本以当轮实际输出记录；命令不得执行写入 SQL。

- [x] **Step 2：替换 README 的过期 Flyway 段落**

将 README 的当前态改为以下事实，而不是“V3 未执行”：

```text
截至 2026-08-26，本地持久 Compose 开发库在获得明确批准后已应用 Flyway V1-V4；普通应用和 Compose 后端仍以 FLYWAY_ENABLED=false 启动，常规重启不会重放 migration。V3/V4 的历史迁移与权限回填不应在已有库上手工重放。后续 migration、DDL、备份恢复或卷操作仍须单独审批。
```

在 `test:e2e:compose` 说明下追加：该冒烟会登录，因此不是零写入检查；它会更新登录时间并产生 `auth.login` 审计。

- [x] **Step 3：为历史报告增加“当前状态”附录，不改写过去事实**

在两个 2026-08-14/15 报告中附加带日期的说明：原段落反映该实施窗口，不代表 2026-08-27 当前库状态；当前状态以 2026-08-27 审计和实际只读查询为准。不要替换历史表格内的原始日期、计数或批准结论。

- [x] **Step 4：验证文档一致性**

运行：

```powershell
rg -n 'V3 尚未执行|本轮没有对该库运行 migration|当前事实状态|auth.login|不是零写入' README.md docs/audits docs/superpowers/plans
git diff --check
```

Expected: README 不再以当前语气声称 V3 未执行；旧历史文本必须有日期边界；`git diff --check` 无空白错误。

### Task 3：恢复一次性 MySQL Testcontainers 验证

**Files:**
- Modify: `docs/audits/2026-08-27-erp-total-plan-code-line-audit.md`
- Modify: `docs/audits/2026-08-14-remediation-verification.md`
- Do not modify: `$HOME/.testcontainers.properties`，除非已证明其配置与可用 Docker context 不兼容且获得单独配置变更确认。

**Produces:**
- Docker Desktop/Testcontainers 可用性的独立证据。
- 一次性 MySQL V1-V4 测试的当轮通过结果，或可行动的阻塞记录。

- [x] **Step 1：确认 Docker daemon，而不是只确认 CLI 已安装**

启动 Docker Desktop 后等待以下命令完整成功：

```powershell
docker context ls
docker version --format '{{.Client.Version}}|{{.Server.Version}}'
docker info --format '{{.ServerVersion}}|{{.OSType}}'
```

Expected: `desktop-linux` context 的 server version 非空，且 `docker info` 返回 Linux daemon 信息。若活动 context 仍指向不存在的 `dockerDesktopLinuxEngine` pipe，记录原始错误摘要后停止，不修改项目代码或 Testcontainers 配置。

- [x] **Step 2：重跑一次性 MySQL 专项**

运行：

```powershell
cd erp-server
mvn "-Dtest=FlywayMigrationMySqlTest" test
```

Expected: 5 tests，0 failures，0 errors。该测试仅创建并清理 Testcontainers MySQL 8.4 容器，不连接 `mysql_data_utf8` 持久卷。

- [x] **Step 3：记录结果与 Flyway 兼容性警告**

将退出码、测试数量、Docker Server version 和 Flyway/MySQL 8.4 兼容性警告追加到两份审计报告。不得把 Docker daemon 不可用、镜像拉取失败或 migration 断言失败合并为同一种原因。

### Task 4：执行已授权 Compose 验收与经批准的原子回归

**Files:**
- Modify: `docs/audits/2026-08-27-erp-total-plan-code-line-audit.md`
- Modify: `docs/audits/2026-08-14-remediation-verification.md`

**Approval gate:**

项目 `AGENTS.md` 已授权 Compose 服务操作与 Compose 冒烟。仅在执行 `AtomicUpdateMySqlRegressionTest` 前，必须向用户说明并获得本轮明确确认：该测试会对持久 MySQL 发起受事务保护的写入并回滚，使用受控 `MYSQL_TEST_*` 环境变量，且命令与报告不得输出其值。本 Task 不包含 DDL、Flyway migration、备份恢复、卷删除、镜像构建或部署。

- [x] **Step 1：记录 Compose 前置只读状态**

运行：

```powershell
docker compose ps
Invoke-RestMethod http://127.0.0.1:8080/actuator/health
docker compose exec -T redis redis-cli ping
docker compose exec -T mysql sh -lc 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql --protocol=socket -uroot -N -B erp -e "SELECT version, success FROM flyway_schema_history ORDER BY installed_rank;"'
```

Expected: 记录服务状态和 V1-V4 history；不输出凭据。

- [x] **Step 2：运行已授权的持久 Compose 冒烟并记录允许的副作用**

运行：

```powershell
cd erp-web
npm run test:e2e:compose
```

Expected: 1 passed。报告中只记录允许的登录时间和 `auth.login` 审计副作用，不把该测试误标为零写入。

- [x] **Step 3：仅在本轮明确批准后运行原子 MySQL 回归并清理环境变量**

用户在当前受控 shell 设置批准的 `MYSQL_TEST_URL`、`MYSQL_TEST_USERNAME`、`MYSQL_TEST_PASSWORD` 后运行：

```powershell
cd erp-server
mvn "-Dtest=AtomicUpdateMySqlRegressionTest" test
Remove-Item Env:MYSQL_TEST_URL,Env:MYSQL_TEST_USERNAME,Env:MYSQL_TEST_PASSWORD -ErrorAction SilentlyContinue
```

Expected: 测试通过且事务回滚断言成立。无论命令成功或失败，都要执行变量清理；报告只写变量已清理，不写其值。

### Task 5：最终门禁与交付状态

**Files:**
- Modify: `docs/audits/2026-08-27-erp-total-plan-code-line-audit.md`
- Modify: `docs/audits/2026-08-14-remediation-checkpoints.md`

- [x] **Step 1：串行运行安全验证矩阵**

运行：

```powershell
cd erp-server
mvn test

cd ../erp-web
npm test
npx vue-tsc --noEmit -p tsconfig.app.json
npm run build
npm run test:e2e -- e2e/visual-matrix.spec.ts
npm run test:e2e:real
```

Expected: 每条命令 exit 0；报告记录实际测试数量与既有警告。

- [x] **Step 2：按批准状态合并专项结果**

Task 3、Compose 冒烟与持久 MySQL 原子回归均已通过；当前状态标记为“业务主体、Compose、安全验证与持久 MySQL 原子回归通过”。Task 14 的持久 Compose 参考图像素矩阵仍未复验，故不把历史总计划表述为无条件全部完成。

- [x] **Step 3：审查改动与无关文件**

运行：

```powershell
git diff --check
git diff -- docs/audits README.md docs/superpowers/plans
git status --short
```

Expected: 没有空白错误；仅保留计划、审计和用户已有的工作树改动。不得暂存、提交、清理或覆盖用户已有修改。

## 完成标准

- 总计划的 16 个 Task 和 P1/P2 有当前事实矩阵，不以历史未勾选项表示未实施。
- README 不再以当前时态否认已获批的 V1-V4 持久 Flyway 状态，且准确披露 Compose 冒烟登录副作用。
- Docker daemon 可用时，一次性 MySQL `FlywayMigrationMySqlTest` 5 项通过；否则审计记录精确的环境阻塞原因。
- 原子 MySQL 回归在本轮获得单独授权后执行，完整记录其事务写入/回滚边界、退出码和环境变量清理动作；不得把 Compose 冒烟误标为零写入检查。
- 不发生未批准的 migration、DDL、卷操作、部署、提交或外部状态修改。
