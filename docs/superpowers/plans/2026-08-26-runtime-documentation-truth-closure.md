# 运行文档事实收口实施计划

> **替代说明（2026-08-27）：** 本文中的文档修改任务已由 `docs/superpowers/plans/2026-08-27-erp-total-plan-fact-closure.md` 的 Task 2 接管，因为后者还纳入了 Docker daemon 预检、当轮专项测试结果和持久环境审批门禁。

> **面向智能执行器：** 必须使用 `superpowers:executing-plans`，按任务逐项执行本计划。步骤使用复选框（`- [ ]`）追踪。

**目标：** 在保留带日期历史记录的前提下，让当前 README 和现行计划元数据准确反映已经获批的持久 Compose Flyway V4 状态，以及 Compose 冒烟登录带来的写入副作用。

**架构：** 本计划仅修改文档，不改变应用行为、迁移文件、数据库数据、Docker 镜像、依赖、凭据或 E2E 实现。当前运行文档应以已观察到的持久环境状态为准；已完成和历史计划保留其原实施窗口内的事实，但增加带日期的替代说明，避免读者将其误认为当前运行状态。

**技术栈：** Markdown、Docker Compose 只读检查、Git diff 检查。

## 审计依据

- `README.md:66` 表示持久 Flyway V3 尚未应用，且未执行 migration 或 DDL。2026-08-26 的 Compose 只读查询从 `erp.flyway_schema_history` 返回了成功的 `1`、`2`、`3`、`4` 版本。
- `docs/audits/2026-08-26-generic-product-bom-gap-closure-verification.md:72-74` 已记录获批后的 V4 状态，也正确说明 `npm run test:e2e:compose` 会登录，并更新 `last_login_at`、`updated_at` 和写入一条 `auth.login` 审计记录。
- `docs/superpowers/plans/2026-08-26-product-bom-regression-and-plan-closure.md:19,207` 仍将 Compose 冒烟描述为只读或零写入，与其验证报告矛盾。
- `docs/superpowers/plans/2026-08-20-generic-erp-product-bom-completion.md:20-22` 和 `docs/superpowers/plans/2026-08-20-generic-erp-product-bom-neutralization.md:16` 都是带日期的实施窗口快照，但附近表述可能被理解为当前持久环境状态。

## 全局约束

- 不执行 `docker compose up`、`docker compose down`、镜像构建、Flyway migration、DDL、DML、备份、恢复、卷操作、部署、提交、推送，或任何会登录持久 Compose 服务的 E2E。
- 不修改 `FLYWAY_ENABLED=false`；应明确它是应用和 Compose 的正常启动设置，用于防止自动重复应用迁移，而不是持久 schema 仍低于 V4 的证据。
- 不覆盖历史结果，也不得把未保存“先写失败测试”日志的步骤标记为已证实；仅添加带日期的澄清或替代说明。
- 不输出凭据、JWT、Cookie、完整连接串、数据库 dump 内容或容器环境变量。
- 专用 Testcontainers MySQL 验证仅属于一次性基础设施证据，不能据此确认持久 Compose schema 版本。

---

### 任务 1：修正当前运行指引

**文件：**
- 修改：`README.md:62-66`
- 修改：`README.md:82-93`

**接口：**
- 消费：持久 Compose 的 Flyway history 和已完成的验证报告。
- 产出：README 中的迁移与 E2E 指引能够安全反映当前本地环境。

- [ ] **步骤 1：通过只读查询取得当前持久 history**

在仓库根目录运行：

```powershell
docker compose ps
docker compose exec -T mysql sh -lc 'mysql --protocol=socket -uroot -p"$MYSQL_ROOT_PASSWORD" --skip-column-names -e "SELECT version, success FROM erp.flyway_schema_history ORDER BY installed_rank;"'
```

预期：MySQL Compose 服务健康，查询返回成功的 V1、V2、V3、V4 行。不得执行任何写入语句。

- [ ] **步骤 2：替换 README 中过期的当前状态段落**

将以 `Flyway 在应用、Compose 和普通 H2 测试中均默认关闭` 开头的段落替换为包含以下事实的表述：

```markdown
Flyway 在应用、Compose 和普通 H2 测试中默认关闭：`FLYWAY_ENABLED=false`。持久 Compose `erp` schema 已在 2026-08-26 经明确批准的维护窗口迁移至 Flyway V4；正常 Compose 启动保持该开关为 `false`，不会自动重放 V1-V4。V1-V4 仍由一次性 MySQL 8.4 Testcontainers 验证，不能以该一次性验证代替对持久环境的只读核验。
```

保留已有警告：持久数据库不得重新执行 `sql/schema.sql`、`sql/permission.sql` 或 `sql/data.sql`。

- [ ] **步骤 3：在持久 Compose E2E 命令旁说明写入副作用**

紧接现有 `test:e2e:compose` 指引后，添加以下明确边界：

```markdown
- `test:e2e:compose` 使用持久 Compose 服务，必须登录；当前登录会更新管理员 `last_login_at`、`updated_at`，并写入一条 `auth.login` 审计记录。因此它不是严格零写入验收，不能在要求持久库完全只读时运行。
```

保留既有要求：运行前仍须确认 Compose 镜像、数据库状态和执行权限。

- [ ] **步骤 4：验证 README 文案和空白**

运行：

```powershell
rg -n 'V3 尚未执行|本轮没有对该库运行 migration|严格零写入' README.md
git diff --check -- README.md
```

预期：搜索退出码为 `1`，不再出现过期表述；`git diff --check` 退出码为 `0`。

### 任务 2：统一现行与历史计划元数据

**文件：**
- 修改：`docs/superpowers/plans/2026-08-26-product-bom-regression-and-plan-closure.md:11-20,205-207`
- 修改：`docs/superpowers/plans/2026-08-20-generic-erp-product-bom-completion.md:18-23`
- 修改：`docs/superpowers/plans/2026-08-20-generic-erp-product-bom-neutralization.md:14-16`
- 修改：`docs/audits/2026-08-26-plan-code-line-audit.md`

**接口：**
- 消费：任务 1 修正后的当前运行表述和带日期验证报告。
- 产出：唯一明确的当前运行来源，以及不会被误解为当前 Compose 事实的历史计划快照。

- [ ] **步骤 1：为已完成的 2026-08-26 回归计划增加带日期的更正说明**

在既有执行状态说明后增加一段带日期文字，说明本计划本身没有执行 migration、DDL、数据修复、卷操作或显式业务写入路由；但其记录的 Compose 冒烟必须登录，因此产生了验证报告中已说明的认证/审计写入。

不改变任务复选框和历史测试证据，仅将两句不安全表述改为：

```markdown
Compose 验收只使用已运行服务进行页面烟测；该路径必须登录，因而不是严格零写入。
```

```markdown
记录后续命令不会执行 migration、schema 变更、卷操作、数据修复或显式业务写入路由；另行记录必经的 Compose 登录写入副作用。
```

- [ ] **步骤 2：将两处 V3 未应用表述标为历史快照**

在两份 2026-08-20 计划文件中，让已有的 V3 未应用结论明确标注为 `2026-08-20`，并追加简短的当前状态链接：

```markdown
该判断仅描述 2026-08-20 的实施窗口；当前持久 Compose schema 已在后续明确批准下到 Flyway V4，见 `docs/audits/2026-08-26-generic-product-bom-gap-closure-verification.md`。
```

不得改变原实施范围决策，也不得声称 2026-08-20 的实施窗口本身执行了持久 migration。

- [ ] **步骤 3：追加审计附录，记录准确发现**

向 `docs/audits/2026-08-26-plan-code-line-audit.md` 追加 `## 运行文档事实收口（2026-08-26）` 小节，内容包括：

```markdown
- 产品/BOM业务实现、测试和计划收口仍无活动功能待办。
- README 曾将 2026-08-20 的 V3 未执行快照表述为当前状态；已按 Compose 只读 Flyway history V1-V4 成功结果更正。
- Compose smoke 不访问业务写路由，但登录会更新管理员登录时间并写入 `auth.login` 审计，故不可描述为零写入；该副作用不等同于 migration、DDL、数据修复或卷操作。
```

引用完整验证报告，不重复记录凭据、查询原始输出或备份细节。

- [ ] **步骤 4：运行文档一致性检查**

运行：

```powershell
rg -n -i '只读页面烟测|no database write|本轮没有对该库运行 migration|V3 尚未执行' README.md docs/superpowers/plans/2026-08-26-product-bom-regression-and-plan-closure.md
git diff --check -- README.md docs/superpowers/plans/2026-08-26-product-bom-regression-and-plan-closure.md docs/superpowers/plans/2026-08-20-generic-erp-product-bom-completion.md docs/superpowers/plans/2026-08-20-generic-erp-product-bom-neutralization.md docs/audits/2026-08-26-plan-code-line-audit.md
git diff -- README.md docs/superpowers/plans/2026-08-26-product-bom-regression-and-plan-closure.md docs/superpowers/plans/2026-08-20-generic-erp-product-bom-completion.md docs/superpowers/plans/2026-08-20-generic-erp-product-bom-neutralization.md docs/audits/2026-08-26-plan-code-line-audit.md
git status --short
```

预期：当前 README 与现行计划不再把 Compose 冒烟描述为只读或零写入；历史 V3 表述有清晰日期；`git diff --check` 退出码为 `0`。不得暂存或提交文件。

### 任务 3：保留验证边界

**文件：**
- 审阅：`docs/audits/2026-08-26-generic-product-bom-gap-closure-verification.md:70-90`
- 审阅：`docker-compose.yml`
- 审阅：`erp-web/e2e/compose-smoke.spec.ts:42-111`

**接口：**
- 消费：已修正的文档和既有烟测实现。
- 产出：证据记录能够区分“文档说明的副作用”和“新的持久操作”。

- [ ] **步骤 1：确认没有引入新的运行时操作**

仅使用只读检查：

```powershell
docker compose ps
git diff -- docker-compose.yml erp-web/e2e/compose-smoke.spec.ts docs/audits/2026-08-26-generic-product-bom-gap-closure-verification.md
```

预期：这次文档收口不修改 Compose 配置、烟测实现或验证报告中已有的事实更正。

- [ ] **步骤 2：不得为文档验证重跑 Compose 冒烟**

不得运行 `npm run test:e2e:compose`。它的登录行为会向持久数据库写入。既有成功冒烟证据只对其先前运行日期有效；本计划仅将该边界说清楚。

- [ ] **步骤 3：执行风险相称的最终检查**

运行：

```powershell
git diff --check
git status --short
```

预期：没有空白错误或生成物。本计划引入的变更仅限五份列出的文档和本计划文件；既有无关工作树改动保持不动。

## 计划自审

- **需求覆盖：** 计划修正每个已经证实的不一致：README 的 V3/V4 状态、Compose 冒烟零写入表述、含糊的历史 V3 快照和审计轨迹。
- **安全覆盖：** 所有运行态检查均为只读。计划明确禁止持久写入、迁移、登录 E2E、卷操作、部署和提交。
- **占位符扫描：** 每个任务均给出确切文件、替换文案、命令、预期结果，以及一条明确不能运行的命令。
- **接口一致性：** 文档与既有 `FLYWAY_ENABLED=false` 配置、Compose 冒烟登录流程和 V4 验证报告一致；不涉及公开 API 变更。

## 执行交接

计划已保存至 `docs/superpowers/plans/2026-08-26-runtime-documentation-truth-closure.md`。

1. **会话内执行：** 应用仅文档改动，并运行所列只读检查。
2. **暂缓：** 将计划保留为明确的剩余收口项；在任务 1-3 通过前，不得将 README 和现行计划表述为已完全协调。
