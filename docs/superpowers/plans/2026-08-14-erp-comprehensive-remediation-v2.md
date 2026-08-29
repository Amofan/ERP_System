# ERP 全量差距修复 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use `superpowers:subagent-driven-development` (recommended) or `superpowers:executing-plans` to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

> **文档状态（2026-08-27）：** 历史计划。本文复选框与 `[x]/[ ]` 仅保留原实施窗口的执行痕迹，不表示 2026-08-27 的当前完成率或待办状态。当前事实以 `docs/audits/2026-08-27-erp-total-plan-code-line-audit.md` 和 `docs/superpowers/plans/2026-08-27-erp-total-plan-fact-closure.md` 为准。

**Goal:** 逐项关闭 `docs/audits/2026-08-14-plan-compliance-audit.md` 中全部 P1、P2 差距，使 ERP 的前后端契约、真实数据、业务状态、导出、审计、数据库演进、真实浏览器流程和十页视觉验收达到可重复验证的完成状态。

**Architecture:** 保留现有 Vue 3 通用业务页、Mock/real adapter、Spring Boot 分层、MyBatis-Plus、MySQL、Redis 与 Docker Compose 架构。修复按“先冻结契约和验收口径，再建立 VO/查询边界，再修数据与交互一致性，最后补齐真实 E2E 和视觉证据”的顺序推进；数据库迁移文件可以编写和在一次性数据库中验证，但不得未经单独确认应用到当前持久化 MySQL。

**Tech Stack:** Java 17、Spring Boot 3.5.9、Spring Security、MyBatis-Plus 3.5.12、MySQL 8.4、Redis 7.4、Flyway、Vue 3.5、TypeScript 5.8、Element Plus 2.10、ECharts 6.1、Vitest 3.2、Playwright 1.62、Docker Compose。

## Global Constraints

- 可见页面以 `b5435616-2a4b-4d72-bb79-d9b259e699c7.png` 为样式、模块、KPI 名称与图表构成权威；行为、API、校验、安全和持久化以 `ERP后台管理系统_完整代码生成提示词与架构.md` 为权威。
- 销售报表只显示 `销售总额`、`销售成本`、`毛利额`、`毛利率` 四张 KPI 卡；趋势图保持销售额柱状图加成本金额折线图。`orderCount`、`averageOrderValue` 只作为后端扩展字段，不增加可见卡片。
- 十页视觉验收固定覆盖 `1600x900`、`1920x1080`、`390x844`；Playwright 截图参数固定为 `threshold: 0.20`、`maxDiffPixelRatio: 0.08`，不得根据失败结果放宽阈值。
- 不新增多角色编辑能力、角色权限管理页面，也不自动建立销售到应收、采购到库存、生产到库存的业务联动；这三类能力保持产品决策项。
- 不删除、覆盖或重新初始化当前 MySQL/Redis volume；不执行 `docker compose down -v`、`DROP`、`TRUNCATE`、无条件批量 `UPDATE`。
- Flyway 配置、migration 文件和一次性数据库测试可以实现；对当前持久化 MySQL 执行 DDL 前必须再次展示 SQL、表行数、备份命令、锁表影响和回滚方案，并获得用户明确确认。
- Mock E2E、real-adapter E2E、Compose E2E 必须串行执行，不能并发启动三个 Playwright 栈。
- 当前根目录不是 Git 仓库；每个任务以测试证据和变更清单作为检查点，不编造 `git diff` 或提交记录。若执行期间初始化 Git，再补做 `git diff --check`、`git diff`、`git status --short`。
- 控制器必须在每个 Task 结束、下一 Task 开始前，向 `docs/audits/2026-08-14-remediation-checkpoints.md` 追加一个不可覆盖的检查点，至少记录 Task 编号、实际变更文件、执行命令、退出码/结果摘要、未验证项和数据库审批状态。没有文件改动或数据库操作时也必须明确写 `None`/`Not applicable`；不得在检查点中写入凭据、匹配行内容或把未验证事项描述为通过。
- 不增加与差距关闭无关的大型依赖、全局重构、营销页或新增业务模块。

---

## 1. 当前基线与完成定义

### 1.1 已验证基线

实施开始前保留以下基线，不把历史结果冒充实施后的新证据：

| 层级 | 2026-08-14 已有结果 | 本计划最终必须重新运行 |
|---|---|---|
| Backend | 普通 Maven 测试 33 通过，3 个 MySQL 专用测试跳过 | `mvn test`，并单独运行 MySQL 原子回归测试 |
| Frontend unit | 9/9 通过 | `npm test` |
| Frontend build | 构建通过，有大包警告 | `npm run build` |
| Mock E2E | 7/7 单独运行通过 | `npm run test:e2e` |
| Real E2E | 4/4 通过 | `npm run test:e2e:real`，补齐七类业务流程 |
| Compose E2E | 1/1 通过 | `npm run test:e2e:compose` |
| Services | MySQL/Redis/backend healthy，frontend running | `docker compose ps`、health、Redis `PONG` |

### 1.2 完成定义

只有同时满足以下条件，才可以把“差距修复完成”写入交付结论：

1. P1-01 至 P1-09 全部关闭。
2. P2-01 至 P2-07 全部关闭，或有用户批准的明确保留项。
3. 42 章审计中的所有强制章节为 `Complete`，或记录为已批准的产品级偏离。
4. 所有新接口都有后端集成测试、前端类型和至少一个消费路径验证。
5. 所有状态按钮、Mock 状态迁移和真实后端状态迁移使用同一张状态矩阵。
6. 十页在三个视口均无横向溢出、局部裁切、空白图表、控制台错误和页面错误，并通过固定阈值截图对比。
7. 当前持久化 MySQL 未在无确认条件下执行 migration。
8. 最终报告明确区分已验证、未验证、合理偏离、产品待决和剩余风险。

## 2. 差距到任务追踪

| Gap ID | 差距 | 修复任务 | 关闭证据 |
|---|---|---|---|
| P1-01 | Dashboard 环比、环形图中心、时间范围是假数据或不可控 | Task 7 | Dashboard 集成测试、组件测试、real E2E |
| P1-02 | 客户、供应商、商品、角色、部门、分类、销售人员是硬编码或缺失 | Task 4、Task 5 | Lookup API 测试、Mock 测试、抽屉组件测试 |
| P1-03 | 报表契约、固定 KPI、趋势、精确导出路由不完整 | Task 2、Task 8 | 报表契约测试、下载 E2E |
| P1-04 | Mock 报表分类与 UI 值不一致 | Task 8 | Mock 分类过滤测试 |
| P1-05 | 前端校验、状态按钮、Mock 状态机与后端不一致 | Task 6 | 组件测试、Mock 测试、真实 API 错误路径 |
| P1-06 | 报表明细固定第一页 100 条，无 UI 分页和空状态 | Task 8 | page 2、pageSize、total、empty 测试 |
| P1-07 | Controller 返回 Entity/Map，缺失响应 VO | Task 1、Task 2、Task 3 | JSON/OpenAPI 暴露面测试 |
| P1-08 | 七类高价值真实浏览器流程未闭环 | Task 13 | real-adapter 串行 E2E |
| P1-09 | 十页没有可重复的原型对比 | Task 14 | 30 个视口结果和 manifest |
| P2-01 | Blob 导出绕过共享 Axios 行为 | Task 9 | request 单测、401/timeout/download E2E |
| P2-02 | 审计 action 不稳定、target_id 为空、失败路径不完整 | Task 10 | 审计集成测试和数据库断言 |
| P2-03 | 客户、供应商、用户状态缺少 allow-list | Task 10 | HTTP 400 且无数据库写入 |
| P2-04 | SalesOrderItem 无时间戳，项目无 schema 版本机制 | Task 11 | Flyway 一次性 MySQL 测试、审批门禁记录 |
| P2-05 | Header 占位行为、图标可访问名、busy/disabled 状态不完整 | Task 12 | 组件测试、键盘测试、E2E |
| P2-06 | Mock 导出仅当前页 CSV，查看模式显示外键 ID | Task 5、Task 9 | 全量过滤导出测试、标签展示测试 |
| P2-07 | README 与迁移、视觉、测试现实存在偏差 | Task 15 | README 和审计复核 |
| P3-01 | 用户是否支持多角色、是否增加角色权限页面 | 不实施 | 保持单角色原型行为，记录产品待决 |
| P3-02 | 三条自动业务联动 | 不实施 | 保持状态更新，不擅自创造业务规则 |

## 3. 阶段与依赖

```text
Phase 0  Task 0 基线冻结
   |
Phase 1  Task 1 共享契约 -> Task 2 Dashboard/报表 VO -> Task 3 业务 VO
   |
Phase 2  Task 4 Lookup API -> Task 5 前端 Lookup/标签
   |                              |
   +--------------------------> Task 6 校验/状态机
   |
Phase 3  Task 7 Dashboard -> Task 8 报表 -> Task 9 导出
   |
Phase 4  Task 10 状态/审计 -> Task 11 准备阶段 -> Task 12 可用性收口
                                      |                 |
                                      +-> Task 11 持久阶段（单独审批）
                                                        |
Phase 5  Task 13 真实业务 E2E
   |
Phase 6  Task 14 十页视觉验收（源代码当前态 Compose 子步骤等待 Task 11 持久阶段）
   |
Phase 7  Task 15 全量验证与 42 章复审（最终完成声明等待 Task 11 持久阶段）
```

- Task 2、Task 3 依赖 Task 1 的共享 VO/分页约定。
- Task 5 依赖 Task 4 的 Lookup 路由与响应类型。
- Task 6 依赖 Task 5 已能提供真实选项和查看标签。
- Task 8 依赖 Task 2 的报表类型；Task 9 依赖 Task 8 的精确导出路由。
- Task 11 的 Steps 1-6 是不接触当前持久化 MySQL、不部署时间戳实体的准备阶段；Steps 7-10 是需要单独确认的持久阶段。Task 12、Task 13、Task 14 只依赖准备阶段，不因持久 DDL 审批待定而停止。
- Task 13 必须在 Task 4 至 Task 10、Task 11 准备阶段和 Task 12 完成后执行，避免 E2E 重复返工；它不依赖 Task 11 持久阶段。
- Task 14 可以在 Task 11 持久阶段待定时完成参考裁剪、Mock/real 视觉与布局验收；需要当前源代码镜像的 Compose 验证仍必须等待 Task 11 持久阶段完成，且最终截图只能在对应功能和布局冻结后生成。
- Task 11 持久阶段必须在关闭 P2-04、执行源代码当前态 Compose 验证以及 Task 15 声明全量修复完成之前完成。审批未给出时，这些项目保持“已准备、未执行/未验证”，但不阻塞 Task 12 至 Task 14 的其余工作。

---

## Phase 0: 冻结基线与契约

### Task 0: 建立可执行基线和变更清单

**Files:**
- Create: `docs/audits/2026-08-14-remediation-baseline.md`
- Create: `docs/audits/2026-08-14-remediation-file-manifest.txt`
- Create: `docs/audits/2026-08-14-remediation-checkpoints.md`
- Read: `docs/audits/2026-08-14-plan-compliance-audit.md`
- Read: `docs/decisions/2026-08-14-report-and-visual-authority.md`
- Read: `ERP后台管理系统_完整代码生成提示词与架构.md`

**Produces:**
- 一份只记录实施前事实的基线文档。
- 一份排序后的文件时间戳清单，用于在无 Git 环境下识别本计划改动。
- 一份每个 Task 都追加测试证据、变更文件和审批状态的持久检查点台账。
- 后续任务统一使用的 API、状态和视觉权威声明。

- [ ] **Step 1: 记录当前文件清单**

```powershell
$rootFiles = Get-Item README.md,docker-compose.yml,.env.example,.gitignore
$sourceFiles = Get-ChildItem -Recurse -File docs,erp-web,erp-server,sql |
  Where-Object { $_.FullName -notmatch '[\\/](node_modules|target|dist|test-results|playwright-report|artifacts)[\\/]' }
$rootFiles + $sourceFiles |
  Sort-Object FullName |
  ForEach-Object { '{0}`t{1}`t{2:o}' -f $_.FullName,$_.Length,$_.LastWriteTimeUtc } |
  Set-Content -Encoding utf8 docs/audits/2026-08-14-remediation-file-manifest.txt
```

Expected: 文件清单包含绝对路径、大小和 UTC 修改时间，不包含密钥内容。

- [ ] **Step 2: 记录服务和测试基线**

```powershell
docker compose ps
Invoke-RestMethod http://127.0.0.1:8080/actuator/health
docker compose exec -T redis redis-cli ping
```

把命令时间、退出码和结果摘要写入 `docs/audits/2026-08-14-remediation-baseline.md`。Expected: backend 为 `UP`，Redis 为 `PONG`；若服务未启动，只启动现有容器，不重建镜像、不删除 volume。

- [ ] **Step 3: 只读确认当前持久 MySQL 的 REPORT_VIEWER 前置条件**

```powershell
docker compose exec -T mysql sh -lc 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysql -u root -N -B erp -e "SELECT role_code,status FROM sys_role WHERE role_code = '\''REPORT_VIEWER'\'';"'
```

把命令时间、退出码和仅包含角色代码/状态的结果摘要写入基线文档。2026-08-14 当前已验证结果为 `REPORT_VIEWER ACTIVE`，不得把 `sql/permission.sql` 中的初始化语句当成持久 volume 已具备该角色的替代证据。

如果其他环境返回零行，只记录缺失并保持最终“可分配”验收项未完成。可以准备仅针对 `REPORT_VIEWER` 和 `reports:sales:view` 关联的幂等 DML、执行前预览查询、预期影响行数与回滚语句，但执行该 DML 是独立的持久数据库写操作，必须另行展示并获得明确确认；Task 0 不执行该写入。

- [ ] **Step 4: 冻结报表和视觉口径**

在基线文档逐字写明以下不可变规则：

```text
销售报表可见 KPI 顺序：销售总额、销售成本、毛利额、毛利率。
趋势图：salesAmount 柱状系列 + costAmount 折线系列。
视觉视口：1600x900、1920x1080、390x844。
截图阈值：threshold 0.20，maxDiffPixelRatio 0.08。
```

- [ ] **Step 5: 冻结状态矩阵来源**

把当前后端服务允许的状态写入基线文档：

| 模块 | 编辑 | 删除 | 工作流动作 |
|---|---|---|---|
| 销售 | `PENDING_REVIEW` | `PENDING_REVIEW`,`CANCELLED` | approve: `PENDING_REVIEW -> PENDING_SHIP`; ship: `APPROVED/PENDING_SHIP -> SHIPPED` |
| 采购 | `PENDING_REVIEW` | `PENDING_REVIEW`,`CANCELLED` | approve: `PENDING_REVIEW -> PENDING_RECEIVE`; receive: `APPROVED/PENDING_RECEIVE -> RECEIVED` |
| 生产 | `PENDING`,`RELEASED`,`PAUSED` | `PENDING`,`CANCELLED` | release、start/resume、pause、complete 按现有服务执行 |
| 库存 | 无通用编辑/删除 | 无 | stock-in、stock-out，数量必须大于 0 |
| 应收 | 无通用编辑/删除 | 无 | receive，`0.01 <= amount <= outstandingAmount` |
| 客户/供应商 | 允许编辑 | 仅无业务引用时删除 | status 仅 `ACTIVE/DISABLED` |
| 用户 | 允许编辑，默认管理员仍受服务保护 | 默认管理员不可删除 | status 仅 `ACTIVE/DISABLED`，可重置密码 |

- [ ] **Step 6: 初始化并回填逐任务检查点台账**

创建 `docs/audits/2026-08-14-remediation-checkpoints.md`，固定每条记录包含以下字段：

```text
Task / Date / Status
Changed files
Commands and exit/results
Unverified items
Database approval state
Evidence paths
```

先依据本轮现有证据回填 Task 0 和 Task 1：Task 0 记录基线、164 条文件清单、服务健康、Redis `PONG`、`REPORT_VIEWER ACTIVE` 和未执行数据库写入；Task 1 记录实际六个源代码/测试文件、fresh red/green Maven 日志、`npx vue-tsc -b --pretty false` exit 0 和当前评审待定状态。回填证据不修改 Task 1 的勾选或完成判定，Task 1 是否完成由控制器/评审者决定。

从 Task 2 开始，控制器必须在派发下一 Task 前追加记录；任何命令未运行、条件跳过或审批未给出，都必须进入 `Unverified items` 或 `Database approval state`。

- [ ] **Step 7: 审核基线和检查点文档**

```powershell
$placeholderPattern = ('TO' + 'DO|TB' + 'D|待' + '补|以后' + '处理')
Select-String -Path docs/audits/2026-08-14-remediation-baseline.md,docs/audits/2026-08-14-remediation-checkpoints.md -Pattern $placeholderPattern
```

Expected: 无匹配；基线只写当前事实和固定验收规则，检查点准确区分通过证据、未验证项和数据库审批状态。

---

## Phase 1: 建立稳定响应契约

### Task 1: 建立共享响应 VO 与映射边界

**Files:**
- Create: `erp-server/src/main/java/com/example/erp/common/vo/LookupOptionVO.java`
- Create: `erp-server/src/main/java/com/example/erp/common/vo/DictionaryOptionVO.java`
- Create: `erp-server/src/main/java/com/example/erp/common/vo/PageVOMapper.java`
- Create: `erp-server/src/test/java/com/example/erp/contract/ResponseExposureIntegrationTest.java`
- Modify: `erp-web/src/types/common.ts`
- Create: `erp-web/src/types/domain.ts`

**Interfaces:**

```java
public record LookupOptionVO(Long value, String label, String code, boolean disabled) {}
public record DictionaryOptionVO(String value, String label) {}

public final class PageVOMapper {
    public static <S, T> PageResult<T> map(PageResult<S> source, Function<S, T> mapper);
}
```

```ts
export interface LookupOption {
  value: number
  label: string
  code: string
  disabled: boolean
}

export interface DictionaryOption {
  value: string
  label: string
}
```

- [ ] **Step 1: 写分页映射失败测试**

在 `ResponseExposureIntegrationTest` 添加测试，构造 `PageResult<Source>`，映射后断言 `total/page/pageSize` 不变、records 类型改变且顺序不变。

```java
assertThat(mapped.total()).isEqualTo(source.total());
assertThat(mapped.page()).isEqualTo(source.page());
assertThat(mapped.pageSize()).isEqualTo(source.pageSize());
assertThat(mapped.records()).extracting(Target::id).containsExactly(2L, 1L);
```

- [ ] **Step 2: 运行失败测试**

```powershell
cd erp-server
mvn -Dtest=ResponseExposureIntegrationTest test
```

Expected: FAIL，原因是 `PageVOMapper` 和 VO 尚不存在。

- [ ] **Step 3: 实现共享 VO 和分页映射**

`PageVOMapper.map` 必须创建新 records 列表，不修改 source；不得使用反射或 `ObjectMapper.convertValue` 作为领域响应映射器。

- [ ] **Step 4: 增加前端稳定类型**

在 `domain.ts` 定义所有业务页共享的基础类型：

```ts
export interface AuditedRecord {
  id: number
  createdAt: string
  updatedAt: string
}

export type ActiveStatus = 'ACTIVE' | 'DISABLED'
export type Money = number
```

- [ ] **Step 5: 验证共享契约**

```powershell
cd erp-server
mvn -Dtest=ResponseExposureIntegrationTest test
cd ../erp-web
npx vue-tsc -b --pretty false
```

Expected: PASS；共享 VO 不包含业务模块字段，前端类型无循环依赖。

### Task 2: 将 Dashboard 和销售报表从 Map 改为类型化 VO

**Files:**
- Create: `erp-server/src/main/java/com/example/erp/dashboard/vo/DashboardSummaryVO.java`
- Create: `erp-server/src/main/java/com/example/erp/dashboard/vo/DashboardTrendPointVO.java`
- Create: `erp-server/src/main/java/com/example/erp/dashboard/vo/ProductSalesRatioVO.java`
- Create: `erp-server/src/main/java/com/example/erp/dashboard/vo/DashboardTodoVO.java`
- Create: `erp-server/src/main/java/com/example/erp/dashboard/vo/RecentDocumentVO.java`
- Create: `erp-server/src/main/java/com/example/erp/dashboard/vo/InventoryAlertVO.java`
- Create: `erp-server/src/main/java/com/example/erp/reports/vo/SalesReportSummaryVO.java`
- Create: `erp-server/src/main/java/com/example/erp/reports/vo/SalesTrendPointVO.java`
- Create: `erp-server/src/main/java/com/example/erp/reports/vo/CategorySalesVO.java`
- Create: `erp-server/src/main/java/com/example/erp/reports/vo/CustomerSalesRankVO.java`
- Create: `erp-server/src/main/java/com/example/erp/reports/vo/SalesReportDetailVO.java`
- Modify: `erp-server/src/main/java/com/example/erp/dashboard/controller/DashboardController.java`
- Modify: `erp-server/src/main/java/com/example/erp/dashboard/service/DashboardService.java`
- Modify: `erp-server/src/main/java/com/example/erp/dashboard/service/impl/DashboardServiceImpl.java`
- Modify: `erp-server/src/main/java/com/example/erp/reports/controller/SalesReportController.java`
- Modify: `erp-server/src/main/java/com/example/erp/reports/service/SalesReportService.java`
- Modify: `erp-server/src/main/java/com/example/erp/reports/service/impl/SalesReportServiceImpl.java`
- Create: `erp-server/src/test/java/com/example/erp/contract/DashboardReportContractIntegrationTest.java`
- Create: `erp-web/src/types/dashboard.ts`
- Create: `erp-web/src/types/reports.ts`

**Produces:**

```java
Result<DashboardSummaryVO>
Result<List<DashboardTrendPointVO>>
Result<List<ProductSalesRatioVO>>
Result<List<DashboardTodoVO>>
Result<List<RecentDocumentVO>>
Result<List<InventoryAlertVO>>
Result<SalesReportSummaryVO>
Result<List<SalesTrendPointVO>>
Result<List<CategorySalesVO>>
Result<List<CustomerSalesRankVO>>
Result<PageResult<SalesReportDetailVO>>
```

`DashboardSummaryVO` 的最终字段固定为：

```java
public record DashboardSummaryVO(
    BigDecimal salesOrderAmount,
    BigDecimal purchaseOrderAmount,
    BigDecimal inventoryValue,
    BigDecimal receivableAmount,
    BigDecimal payableAmount,
    long productionOrderCount,
    BigDecimal salesMoM,
    boolean salesMoMAvailable,
    BigDecimal purchaseMoM,
    boolean purchaseMoMAvailable,
    BigDecimal inventoryMoM,
    boolean inventoryMoMAvailable,
    BigDecimal receivableMoM,
    boolean receivableMoMAvailable,
    BigDecimal payableMoM,
    boolean payableMoMAvailable,
    BigDecimal productionMoM,
    boolean productionMoMAvailable
) {}
```

Dashboard 趋势点固定为 `month/value`，产品占比和待办固定为 `name/value`、`label/count/color`；最新单据和库存预警使用具名字段，不放任意 metadata map。

`SalesReportSummaryVO` 字段固定为：

```java
BigDecimal salesAmount;
BigDecimal costAmount;
BigDecimal grossProfit;
BigDecimal grossMargin;
long orderCount;
BigDecimal averageOrderValue;
```

- [ ] **Step 1: 写原始 Map 暴露失败测试**

测试 `/api/dashboard/*` 与 `/api/reports/sales/*` 的 JSON 字段名、数值类型和缺失字段；使用反射断言 Controller 公共方法返回签名中不存在 `Map`。

```java
assertThat(DashboardController.class.getDeclaredMethods())
    .allSatisfy(method -> assertThat(method.getGenericReturnType().getTypeName()).doesNotContain("Map"));
```

- [ ] **Step 2: 运行失败测试**

```powershell
cd erp-server
mvn -Dtest=DashboardReportContractIntegrationTest test
```

Expected: FAIL，当前 Controller 和 Service 仍返回 `Map<String,Object>`。

- [ ] **Step 3: 创建 VO 并修改 Service 接口**

每个 JDBC row mapper 直接构造对应 record；金额使用 `BigDecimal`，计数使用 `long`，日期使用 `LocalDate`，不把数值转为字符串。

- [ ] **Step 4: 修改 Controller 返回类型**

保留现有 URL、鉴权和 `Result` 包装，只改变 Java 类型边界；现有前端 JSON 字段名保持兼容。

- [ ] **Step 5: 增加前端 Dashboard/报表类型**

```ts
export interface SalesReportSummary {
  salesAmount: number
  costAmount: number
  grossProfit: number
  grossMargin: number
  orderCount: number
  averageOrderValue: number
}
```

Dashboard 类型必须包含每个环比的 `number | null` 和对应 `boolean` 可用标记，供 Task 7 使用。

- [ ] **Step 6: 验证类型化响应**

```powershell
cd erp-server
mvn -Dtest=DashboardReportContractIntegrationTest test
cd ../erp-web
npx vue-tsc -b --pretty false
```

Expected: PASS；Dashboard/报表 Controller、Service 公共签名不再包含原始 Map。

### Task 3: 将业务 Controller 的 Entity 响应改为 VO

**Files:**
- Create: `erp-server/src/main/java/com/example/erp/sales/vo/SalesOrderItemVO.java`
- Create: `erp-server/src/main/java/com/example/erp/sales/vo/SalesOrderVO.java`
- Create: `erp-server/src/main/java/com/example/erp/purchase/vo/PurchaseOrderVO.java`
- Create: `erp-server/src/main/java/com/example/erp/inventory/vo/InventoryItemVO.java`
- Create: `erp-server/src/main/java/com/example/erp/production/vo/ProductionOrderVO.java`
- Create: `erp-server/src/main/java/com/example/erp/finance/vo/ReceivableVO.java`
- Create: `erp-server/src/main/java/com/example/erp/finance/vo/ReceivableStatisticsVO.java`
- Create: `erp-server/src/main/java/com/example/erp/customer/vo/CustomerVO.java`
- Create: `erp-server/src/main/java/com/example/erp/supplier/vo/SupplierVO.java`
- Create: `erp-server/src/main/java/com/example/erp/system/vo/SysUserVO.java`
- Create: `erp-server/src/main/java/com/example/erp/sales/vo/SalesOrderVOAssembler.java`
- Create: `erp-server/src/main/java/com/example/erp/purchase/vo/PurchaseOrderVOAssembler.java`
- Create: `erp-server/src/main/java/com/example/erp/inventory/vo/InventoryItemVOAssembler.java`
- Create: `erp-server/src/main/java/com/example/erp/production/vo/ProductionOrderVOAssembler.java`
- Create: `erp-server/src/main/java/com/example/erp/finance/vo/ReceivableVOAssembler.java`
- Create: `erp-server/src/main/java/com/example/erp/customer/vo/CustomerVOAssembler.java`
- Create: `erp-server/src/main/java/com/example/erp/supplier/vo/SupplierVOAssembler.java`
- Create: `erp-server/src/main/java/com/example/erp/system/vo/SysUserVOAssembler.java`
- Modify: `erp-server/src/main/java/com/example/erp/sales/controller/SalesOrderController.java`
- Modify: `erp-server/src/main/java/com/example/erp/sales/service/SalesOrderService.java`
- Modify: `erp-server/src/main/java/com/example/erp/sales/service/impl/SalesOrderServiceImpl.java`
- Modify: `erp-server/src/main/java/com/example/erp/purchase/controller/PurchaseOrderController.java`
- Modify: `erp-server/src/main/java/com/example/erp/purchase/service/PurchaseOrderService.java`
- Modify: `erp-server/src/main/java/com/example/erp/purchase/service/impl/PurchaseOrderServiceImpl.java`
- Modify: `erp-server/src/main/java/com/example/erp/inventory/controller/InventoryController.java`
- Modify: `erp-server/src/main/java/com/example/erp/inventory/service/InventoryService.java`
- Modify: `erp-server/src/main/java/com/example/erp/inventory/service/impl/InventoryServiceImpl.java`
- Modify: `erp-server/src/main/java/com/example/erp/production/controller/ProductionOrderController.java`
- Modify: `erp-server/src/main/java/com/example/erp/inventory/controller/InventoryController.java`
- Modify: `erp-server/src/main/java/com/example/erp/production/service/ProductionOrderService.java`
- Modify: `erp-server/src/main/java/com/example/erp/production/service/impl/ProductionOrderServiceImpl.java`
- Modify: `erp-server/src/main/java/com/example/erp/finance/controller/ReceivableController.java`
- Modify: `erp-server/src/main/java/com/example/erp/finance/service/ReceivableService.java`
- Modify: `erp-server/src/main/java/com/example/erp/finance/service/impl/ReceivableServiceImpl.java`
- Modify: `erp-server/src/main/java/com/example/erp/customer/controller/CustomerController.java`
- Modify: `erp-server/src/main/java/com/example/erp/customer/service/CustomerService.java`
- Modify: `erp-server/src/main/java/com/example/erp/customer/service/impl/CustomerServiceImpl.java`
- Modify: `erp-server/src/main/java/com/example/erp/supplier/controller/SupplierController.java`
- Modify: `erp-server/src/main/java/com/example/erp/supplier/service/SupplierService.java`
- Modify: `erp-server/src/main/java/com/example/erp/supplier/service/impl/SupplierServiceImpl.java`
- Modify: `erp-server/src/main/java/com/example/erp/system/controller/SysUserController.java`
- Modify: `erp-server/src/main/java/com/example/erp/system/service/SysUserService.java`
- Modify: `erp-server/src/main/java/com/example/erp/system/service/impl/SysUserServiceImpl.java`
- Modify: `erp-server/src/main/java/com/example/erp/sales/mapper/SalesOrderItemMapper.java`
- Modify: `erp-server/src/main/java/com/example/erp/export/ExcelExportService.java`
- Extend: `erp-server/src/test/java/com/example/erp/contract/ResponseExposureIntegrationTest.java`

**Interfaces:**

- `SalesOrderVO` 包含 `customerId`、`customerName`、`items`；`SalesOrderItemVO` 同时包含 `itemId`、`productName`、`sku`，查看模式不得只显示 ID。
- `PurchaseOrderVO` 包含 `supplierId`、`supplierName`。
- `ReceivableVO` 包含 `customerId`、`customerName`。
- `SysUserVO` 包含 `departmentId`、`departmentName`、`roleCode`、`roleName`、`roles`、`permissions`，绝不包含 `passwordHash`。
- 所有分页接口返回 `PageResult<VO>`；创建、更新、状态动作返回对应 VO。

**Complete VO field contract:**

| VO | Java fields |
|---|---|
| `SalesOrderItemVO` | `Long id, Long orderId, Long itemId, String sku, String productName, Integer quantity, BigDecimal unitPrice, BigDecimal discount, BigDecimal amount` |
| `SalesOrderVO` | `Long id, String orderNo, Long customerId, String customerName, BigDecimal totalAmount, LocalDate orderDate, LocalDate deliveryDate, String status, String remark, Long createdBy, LocalDateTime createdAt, LocalDateTime updatedAt, List<SalesOrderItemVO> items` |
| `PurchaseOrderVO` | `Long id, String orderNo, Long supplierId, String supplierName, BigDecimal totalAmount, LocalDate orderDate, LocalDate expectedArrivalDate, String status, String remark, Long createdBy, LocalDateTime createdAt, LocalDateTime updatedAt` |
| `InventoryItemVO` | `Long id, String sku, String productName, String category, String specification, String unit, Integer quantity, Integer availableQuantity, Integer warningThreshold, String status, LocalDateTime createdAt, LocalDateTime updatedAt` |
| `ProductionOrderVO` | `Long id, String orderNo, String productName, Integer plannedQuantity, LocalDate plannedStartDate, LocalDate plannedEndDate, String status, String remark, Long createdBy, LocalDateTime createdAt, LocalDateTime updatedAt` |
| `ReceivableVO` | `Long id, String billNo, Long customerId, String customerName, BigDecimal receivableAmount, BigDecimal receivedAmount, BigDecimal outstandingAmount, LocalDate dueDate, String status, LocalDateTime createdAt, LocalDateTime updatedAt` |
| `ReceivableStatisticsVO` | `BigDecimal total, BigDecimal monthAdded, BigDecimal received, BigDecimal overdue` |
| `CustomerVO` | `Long id, String customerCode, String customerName, String customerType, String contactName, String phone, String status, String address, String remark, LocalDateTime createdAt, LocalDateTime updatedAt` |
| `SupplierVO` | `Long id, String supplierCode, String supplierName, String supplierType, String contactName, String phone, String status, String address, String remark, LocalDateTime createdAt, LocalDateTime updatedAt` |
| `SysUserVO` | `Long id, String username, String realName, String phone, Long departmentId, String departmentName, Long roleId, String roleCode, String roleName, String status, LocalDateTime lastLoginAt, List<String> roles, List<String> permissions, LocalDateTime createdAt, LocalDateTime updatedAt` |

`remark`、`createdBy`、`lastLoginAt` 和数据库允许为空的文本可输出 null；其余必填字段不得无故缺失。`erp-web/src/types/domain.ts` 使用相同 camelCase 字段，`BigDecimal/Integer/Long -> number`、`LocalDate/LocalDateTime -> string`、nullable Java 字段 -> `T | null`。

- [ ] **Step 1: 写敏感字段和标签失败测试**

```java
mockMvc.perform(get("/api/system/users").header("Authorization", adminToken))
    .andExpect(jsonPath("$.data.records[0].passwordHash").doesNotExist())
    .andExpect(jsonPath("$.data.records[0].departmentName").isNotEmpty())
    .andExpect(jsonPath("$.data.records[0].roleCode").isNotEmpty());
```

销售、采购、应收详情分别断言 `customerName`、`supplierName`、`productName` 存在。

- [ ] **Step 2: 运行失败测试**

```powershell
cd erp-server
mvn -Dtest=ResponseExposureIntegrationTest test
```

Expected: FAIL，当前多个接口返回 Entity，销售明细没有商品标签，用户暴露面依赖手动清空字段。

- [ ] **Step 3: 为每个领域创建显式 assembler**

八个显式 Assembler 接收 Entity 或 mapper projection，返回 immutable record；不得把 Entity 直接交给 Controller，不得依赖 Jackson 忽略密码作为唯一保护。`SalesOrderItemMapper` 增加按 orderId 关联 `inventory_item` 的投影查询，填充 `productName` 和 `sku`。

- [ ] **Step 4: 修改 Service 和 Controller 返回类型**

按领域逐个修改并在每个领域后运行编译。`ExcelExportService` 改为消费 VO 列表，字段名保持现有工作簿列定义兼容。

- [ ] **Step 5: 扫描原始 Entity 返回**

```powershell
Select-String -Path erp-server/src/main/java/com/example/erp/*/controller/*.java -Pattern 'Result<.*Entity|Result<PageResult<(SalesOrder|PurchaseOrder|InventoryItem|ProductionOrder|Receivable|Customer|Supplier|SysUser)>'
```

Expected: 无匹配。

- [ ] **Step 6: 验证全领域响应**

```powershell
cd erp-server
mvn -Dtest=ResponseExposureIntegrationTest test
mvn test
```

Expected: PASS；所有 Controller 不再返回 persistence Entity 或原始 Map。

---

## Phase 2: 动态字典、标签与前端状态一致性

### Task 4: 实现动态 Lookup API

**Files:**
- Create: `erp-server/src/main/java/com/example/erp/lookup/controller/LookupController.java`
- Create: `erp-server/src/main/java/com/example/erp/lookup/service/LookupService.java`
- Create: `erp-server/src/main/java/com/example/erp/lookup/service/impl/LookupServiceImpl.java`
- Create: `erp-server/src/main/java/com/example/erp/lookup/vo/ProductLookupVO.java`
- Create: `erp-server/src/main/java/com/example/erp/common/validation/ActiveStatus.java`
- Modify: `erp-server/src/main/java/com/example/erp/common/PageQuery.java`
- Modify: `erp-server/src/main/java/com/example/erp/system/dto/SysUserRequest.java`
- Modify: `erp-server/src/main/java/com/example/erp/system/service/impl/SysUserServiceImpl.java`
- Create: `erp-server/src/test/java/com/example/erp/lookup/LookupControllerIntegrationTest.java`

**Endpoints:**

```text
GET /api/lookups/customers?keyword=
GET /api/lookups/suppliers?keyword=
GET /api/lookups/products?keyword=
GET /api/lookups/roles?keyword=
GET /api/lookups/departments?keyword=
GET /api/lookups/categories?keyword=
GET /api/lookups/salespersons?keyword=
```

**Responses:**

```java
public record ProductLookupVO(
    Long value,
    String label,
    String code,
    BigDecimal unitCost,
    int availableQuantity,
    String category,
    boolean disabled
) {}
```

- customers/suppliers 只返回 `ACTIVE`。
- roles 只返回 `ACTIVE`，必须包含 `REPORT_VIEWER`。
- departments 返回 `sys_department` 当前数据。
- categories 返回 `inventory_item.category` 去重、去空、升序值。
- salespersons 返回 `ACTIVE` 用户，以 `realName` 为 label、用户 ID 为 value。
- products 返回库存商品的 SKU、名称、`unitCost`、可用库存和分类；当前 schema 没有权威销售价字段，销售单价继续由用户输入，不得把成本价自动当作销售价，也不得继续使用前端固定 680/1200 等价格。
- `SysUserRequest` 改为接收 `Long departmentId`、`Long roleId`，Service 按 ID 校验部门存在、角色为 ACTIVE；不再依赖可能重名或改名的部门/角色文本。
- `PageQuery` 增加 `Long salespersonId`；报表优先按用户 ID 过滤，并保留原 `salesperson` 名称参数作为旧客户端兼容路径。
- `PageQuery` 同时增加 `Long customerId`；报表从客户建议项选择后按 ID 精确过滤，并保留 `customer/customerName` 名称参数作为旧客户端兼容路径。

**Endpoint permission matrix:**

| Endpoint | Response | `@PreAuthorize` |
|---|---|---|
| `/api/lookups/customers` | `Result<List<LookupOptionVO>>` | `hasAnyAuthority('sales:order:list','reports:sales:view')` |
| `/api/lookups/suppliers` | `Result<List<LookupOptionVO>>` | `hasAuthority('purchase:order:list')` |
| `/api/lookups/products` | `Result<List<ProductLookupVO>>` | `hasAnyAuthority('sales:order:list','inventory:item:list','production:order:list')` |
| `/api/lookups/roles` | `Result<List<LookupOptionVO>>` | `hasAuthority('system:user:list')` |
| `/api/lookups/departments` | `Result<List<LookupOptionVO>>` | `hasAuthority('system:user:list')` |
| `/api/lookups/categories` | `Result<List<DictionaryOptionVO>>` | `hasAnyAuthority('inventory:item:list','reports:sales:view')` |
| `/api/lookups/salespersons` | `Result<List<LookupOptionVO>>` | `hasAuthority('reports:sales:view')` |

- [ ] **Step 1: 写动态数据失败测试**

测试在事务内插入一个启用客户、一个禁用客户、`REPORT_VIEWER` 角色和新分类，随后请求接口：启用项出现，禁用项不出现，新分类出现，角色代码完整。

- [ ] **Step 2: 写鉴权失败测试**

未登录请求必须返回 401；只有销售报表权限的用户可以读取客户、分类、销售人员报表筛选项，但不能读取用户管理专属角色/部门接口。

- [ ] **Step 3: 运行失败测试**

```powershell
cd erp-server
mvn -Dtest=LookupControllerIntegrationTest test
```

Expected: FAIL，`/api/lookups/*` 尚不存在。

- [ ] **Step 4: 实现参数绑定查询**

所有 keyword 使用 JDBC 参数或 MyBatis 参数绑定；上限固定 100，精确匹配项优先，再按 code/name 排序。不得拼接用户输入到 SQL。集成测试分别使用销售、采购、报表和系统用户管理权限账号验证矩阵中的允许与拒绝结果。

- [ ] **Step 5: 实现端点级权限**

Controller 使用明确的 `@PreAuthorize`；角色和部门要求 `system:user:list`，其余按消费模块列出权限，不以 `permitAll` 处理。

- [ ] **Step 6: 验证 Lookup API**

```powershell
cd erp-server
mvn -Dtest=LookupControllerIntegrationTest test
```

Expected: PASS；新增启用主数据无需重新构建前端即可通过 API 获取。

### Task 5: 前端接入动态 Lookup、标签显示与筛选字典

**Files:**
- Create: `erp-web/src/api/lookups.ts`
- Create: `erp-web/src/composables/useLookupOptions.ts`
- Modify: `erp-web/src/types/common.ts`
- Modify: `erp-web/src/views/pageConfigs.ts`
- Modify: `erp-web/src/components/common/RecordDrawer.vue`
- Modify: `erp-web/src/views/reports/sales.vue`
- Modify: `erp-web/src/mock/service.ts`
- Modify: `erp-web/src/mock/seed.ts`
- Create: `erp-web/tests/lookups.test.ts`
- Create: `erp-web/tests/record-drawer.test.ts`

**Interfaces:**

```ts
export type LookupKey =
  | 'customers' | 'suppliers' | 'products' | 'roles'
  | 'departments' | 'categories' | 'salespersons'

export interface FieldConfig {
  lookup?: LookupKey
  displayKey?: string
  options?: OptionItem[]
}

export async function loadLookup(key: LookupKey, keyword?: string): Promise<OptionItem[]>
```

`SysUserRequest` 的最终 Java 签名固定为：

```java
public record SysUserRequest(
    @NotBlank String username,
    @NotBlank String realName,
    @NotBlank String phone,
    @NotNull Long departmentId,
    @NotNull Long roleId,
    ActiveStatus status
) {}
```

用户表单字段固定改为 `departmentId`、`roleId`；报表筛选使用 `customerId`、`salespersonId`。客户、角色、部门、销售人员的 option `value` 均为 number，分类的 value 为 string，不允许同一字段在 Mock 模式返回 string、real 模式返回 number。

- [ ] **Step 1: 写硬编码移除失败测试**

测试 `pageConfigs.ts` 的销售客户、采购供应商、用户角色/部门字段只声明 `lookup`，不携带五条静态 options；角色返回项包含 `REPORT_VIEWER`。

- [ ] **Step 2: 写抽屉加载与错误测试**

挂载 `RecordDrawer`，打开新增销售订单时断言调用 `customers` 和 `products`；请求失败时显示字段级错误和重试按钮，不提交空 ID。

- [ ] **Step 3: 运行失败测试**

```powershell
cd erp-web
npm test -- --run tests/lookups.test.ts tests/record-drawer.test.ts
```

Expected: FAIL，当前字段仍使用静态 options。

- [ ] **Step 4: 实现无陈旧缓存的 Lookup 加载**

每次打开抽屉重新请求当前字段 lookup；同一次打开过程中复用 Promise，关闭后清除。这样主数据新建后再次打开即可看到，不引入全局缓存失效复杂度。

- [ ] **Step 5: 将查看模式从 ID 改为标签**

优先使用 Task 3 VO 中的 `customerName`、`supplierName`、`productName`、`departmentName`、`roleName`。只有标签字段确实缺失时才使用当前 lookup 映射，界面不得直接显示 `customerId=1` 一类技术值。

编辑已引用但当前已停用的客户、供应商或商品时，把 VO 中的现有 ID/标签加入一个 `disabled: true` 的本地回显项；用户可以看见原值，但不能重新选择其他停用项。加载失败时显示“名称加载失败”，不得退回显示裸 ID。

- [ ] **Step 6: 接入报表筛选项**

分类和销售人员使用 lookup；客户保留原型中的输入框外观时，使用远程建议而不是固定 select。选择建议项后发送 `customerId`，纯文本输入继续发送兼容参数 `customer`；销售人员发送 `salespersonId`，分类发送 `category`。

- [ ] **Step 7: 补齐 Mock Lookup**

Mock 必须从 `mock/seed.ts` 当前业务数据动态派生客户、供应商、商品、分类、部门、角色和销售人员；`REPORT_VIEWER` 必须存在。

- [ ] **Step 8: 验证标签与动态选项**

```powershell
cd erp-web
npm test -- --run tests/lookups.test.ts tests/record-drawer.test.ts tests/mock-service.test.ts
npx vue-tsc -b --pretty false
```

Expected: PASS；源码中不再存在五家公司和角色列表作为表单 options 的硬编码数组。

### Task 6: 对齐前端校验、按钮可见性与 Mock 状态机

**Files:**
- Create: `erp-web/src/utils/validation.ts`
- Create: `erp-web/src/utils/stateMatrix.ts`
- Modify: `erp-web/src/types/common.ts`
- Modify: `erp-web/src/views/pageConfigs.ts`
- Modify: `erp-web/src/components/common/RecordDrawer.vue`
- Modify: `erp-web/src/components/common/BusinessTablePage.vue`
- Modify: `erp-web/src/mock/service.ts`
- Create: `erp-web/tests/validation.test.ts`
- Create: `erp-web/tests/state-matrix.test.ts`
- Extend: `erp-web/tests/business-table-page.test.ts`
- Extend: `erp-web/tests/mock-service.test.ts`

**Interfaces:**

```ts
export type ValidationRule =
  | { kind: 'required'; message: string }
  | { kind: 'positive'; min: number; precision?: number; message: string }
  | { kind: 'phone'; message: string }
  | { kind: 'dateAfterOrEqual'; otherKey: string; message: string }
  | { kind: 'range'; min: number; max: number; message: string }

export type RowPredicate = (row: BusinessRecord) => boolean

export interface BusinessPageConfig {
  canEdit?: boolean | RowPredicate
  canDelete?: boolean | RowPredicate
}
```

**Required validation:**

| 场景 | 浏览器规则 |
|---|---|
| 销售明细数量 | 整数，最小 1 |
| 销售单价 | 两位小数，最小 0.01 |
| 折扣 | 两位小数，0.01 到 100 |
| 销售交货日 | 不早于订单日期 |
| 采购金额 | 两位小数，最小 0.01 |
| 采购到货日 | 不早于采购日期 |
| 生产数量 | 整数，最小 1 |
| 生产结束日 | 不早于开始日 |
| 收款金额 | 两位小数，最小 0.01，最大未收金额 |
| 联系电话/用户手机号 | `^1[3-9]\d{9}$` 或允许项目已存在的座机格式 `^0\d{2,3}-?\d{7,8}$` |
| 状态 | 客户、供应商、用户只允许 `ACTIVE/DISABLED` |

- [ ] **Step 1: 写校验失败测试**

分别覆盖 0 数量、负金额、三位小数、折扣 0/101、反向日期、0.01 收款、超额收款、错误手机号；断言 invalid 表单不调用 adapter。

- [ ] **Step 2: 写状态按钮失败测试**

为销售、采购、生产各构造每个状态，断言编辑、删除和工作流 action 的显示与 Task 0 状态表完全一致。

- [ ] **Step 3: 写 Mock 状态失败测试**

Mock 对非法更新、删除、重复审核、重复收货、非法开始/暂停/完成和超额出库/收款返回与后端同义的错误；断言失败后记录未改变。

- [ ] **Step 4: 运行失败测试**

```powershell
cd erp-web
npm test -- --run tests/validation.test.ts tests/state-matrix.test.ts tests/business-table-page.test.ts tests/mock-service.test.ts
```

Expected: FAIL，当前仅 required 为主，edit/delete 仍是全局布尔值，Mock 部分状态放行规则不同。

- [ ] **Step 5: 实现规则转换器**

`validation.ts` 把 `ValidationRule[]` 转为 Element Plus `FormRules`；跨字段日期在任一日期变化时重新校验另一个字段。

- [ ] **Step 6: 实现唯一状态矩阵**

`pageConfigs.ts` 和 Mock 均从 `stateMatrix.ts` 导入允许状态集合；不得在组件和 Mock 各复制一套字符串数组。

- [ ] **Step 7: 修正收款输入控件**

`BusinessTablePage` 的 amount 对话框使用 `min=0.01`、`precision=2`、`step=0.01`、`max=outstandingAmount`；提交中禁用确认按钮并阻止双击。

- [ ] **Step 8: 验证校验和状态机**

```powershell
cd erp-web
npm test -- --run tests/validation.test.ts tests/state-matrix.test.ts tests/business-table-page.test.ts tests/mock-service.test.ts
npx playwright test e2e/erp.spec.ts
```

Expected: PASS；非法请求在浏览器提交前被阻止，Mock 与真实后端状态语义一致。

- [ ] **Step 9: 补齐生产状态筛选**

生产订单筛选项必须包含后端可达的 `RELEASED`，显示文案与 `StatusTag` 一致；选择后 Mock 和 real 均发送 `status=RELEASED` 并返回已下达记录。

---

## Phase 3: Dashboard、报表与导出正确性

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

### Task 8: 完成销售报表契约、SQL 分页、分类一致性和精确导出路由

**Files:**
- Modify: `erp-server/src/main/java/com/example/erp/reports/service/impl/SalesReportServiceImpl.java`
- Modify: `erp-server/src/main/java/com/example/erp/reports/controller/SalesReportController.java`
- Modify: `erp-server/src/main/java/com/example/erp/export/ExcelExportService.java`
- Create: `erp-server/src/test/java/com/example/erp/reports/SalesReportIntegrationTest.java`
- Modify: `erp-web/src/api/adapter.ts`
- Modify: `erp-web/src/views/reports/sales.vue`
- Modify: `erp-web/src/mock/service.ts`
- Modify: `erp-web/src/mock/seed.ts`
- Create: `erp-web/tests/sales-report.test.ts`
- Extend: `erp-web/tests/mock-service.test.ts`
- Extend: `erp-web/e2e/real-adapter.spec.ts`

**Contracts:**

```text
GET /api/reports/sales/summary
GET /api/reports/sales/trend
GET /api/reports/sales/category
GET /api/reports/sales/customer-top
GET /api/reports/sales/details?page=1&pageSize=10
GET /api/reports/sales/export
```

`/api/export/reports` 保留兼容，不删除；两个导出路由调用同一个 `ExcelExportService.export("reports", query)`。

前端契约固定为：

```ts
export interface SalesReportQuery {
  startDate?: string
  endDate?: string
  customerId?: number
  customer?: string
  category?: string
  salespersonId?: number
  page: number
  pageSize: number
}

export interface SalesReportData {
  summary: SalesReportSummary
  trend: SalesTrendPoint[]
  category: CategorySales[]
  customerTop: CustomerSalesRank[]
  details: PageResult<SalesReportDetail>
}
```

- [ ] **Step 1: 写报表契约失败测试**

断言四个可见 KPI 字段、两个扩展字段、趋势 sales/cost 字段、精确 export 路由权限和文件类型。

- [ ] **Step 2: 写 SQL 分页失败测试**

插入 105 个不同月份的分组数据，请求 page 11/pageSize 10，断言 total 为 105、records 为最后 5 组；空过滤返回 total 0、records 空数组。随后导出同一筛选，断言工作簿包含 105 条数据行，证明不受旧的 100 组上限影响。

- [ ] **Step 3: 运行后端失败测试**

```powershell
cd erp-server
mvn -Dtest=SalesReportIntegrationTest test
```

Expected: FAIL，当前 details 先加载所有分组再内存分页，精确 export 路由不存在。

- [ ] **Step 4: 实现数据库分页**

使用同一套过滤 CTE/子查询分别执行 count 和 records 查询，records 查询带参数化 `LIMIT ? OFFSET ?`；不得先把全部月份装入 Java 列表。

- [ ] **Step 5: 增加精确导出路由**

Controller 返回 `ResponseEntity<byte[]>`，权限保持 `reports:sales:view`，文件名固定 `销售报表.xlsx`，Content-Type 为 XLSX。

- [ ] **Step 6: 写前端分页和 Empty 失败测试**

测试筛选改变时 page 重置为 1、pageSize 改变重新加载、翻到 page 2 传正确参数、total 0 展示共享 `EmptyState`。

- [ ] **Step 7: 修复 Mock 分类语义**

Mock seed 与 UI/真实数据统一使用库存当前实际分类值；测试可见的每一个分类选项都至少能返回同名 category 结果，不允许 `电子产品` 与 `电子元器件` 混用。

- [ ] **Step 8: 保持原型可见结构**

报表只渲染四张固定 KPI 卡，趋势只渲染 `salesAmount` 柱和 `costAmount` 线；详情表增加 Element Plus pagination 和 EmptyState，不新增第五/第六 KPI 卡。

- [ ] **Step 9: 验证报表**

```powershell
cd erp-server
mvn -Dtest=SalesReportIntegrationTest test
cd ../erp-web
npm test -- --run tests/sales-report.test.ts tests/mock-service.test.ts
npx playwright test -c playwright.real.config.ts -g 'report'
```

Expected: PASS；page 2、empty、category、四 KPI、趋势和精确下载路由全部有证据。

### Task 9: 统一 Blob 导出、busy 状态和 Mock 全量过滤导出

**Files:**
- Modify: `erp-web/src/utils/request.ts`
- Modify: `erp-web/src/api/adapter.ts`
- Modify: `erp-web/src/components/common/BusinessTablePage.vue`
- Modify: `erp-web/src/views/reports/sales.vue`
- Modify: `erp-web/src/mock/service.ts`
- Create: `erp-web/tests/request.test.ts`
- Create: `erp-web/tests/export.test.ts`
- Extend: `erp-web/e2e/real-adapter.spec.ts`

**Interfaces:**

```ts
export async function requestBlob(config: AxiosRequestConfig): Promise<Blob>
```

`requestBlob` 必须复用共享 baseURL、15 秒 timeout、Authorization、401 清理/跳转和错误文案归一化；不得在 adapter 内创建第二个 Axios 实例。

- [ ] **Step 1: 写 requestBlob 失败测试**

覆盖 token header、成功 Blob、Blob 中 JSON 错误提取、timeout、401 清理 auth store 与跳转 login。

- [ ] **Step 2: 写导出 busy 失败测试**

快速点击两次导出按钮，只允许一个网络请求；请求期间按钮 disabled/loading，结束后恢复。

- [ ] **Step 3: 写 Mock 全量导出失败测试**

准备 25 条匹配记录、页面 pageSize 10，导出后断言文件包含 25 条而不是当前页 10 条，并且保留当前筛选条件。

- [ ] **Step 4: 运行失败测试**

```powershell
cd erp-web
npm test -- --run tests/request.test.ts tests/export.test.ts
```

Expected: FAIL，当前导出绕过共享 client，Mock 只序列化已加载页面。

- [ ] **Step 5: 抽取共享响应错误处理**

JSON 与 Blob 请求共同调用 token 注入、401 和 message 提取函数。若后端错误 Blob 的 Content-Type 为 JSON，先读取文本并解析 `message`。

- [ ] **Step 6: 改造 adapter 和页面按钮**

报表调用 `/api/reports/sales/export`，其他模块继续 `/api/export/{module}`；两个页面都保存 `exporting` 状态并使用 `try/finally` 恢复。

- [ ] **Step 7: 实现 Mock 全量导出**

Mock 直接复用无分页副作用的纯过滤函数取得完整匹配集合，或按合法 `pageSize=100` 循环聚合；不得传入突破统一上限的 pageSize。测试数据至少 205 条，断言导出 205 条而不是当前页或前 100 条。若继续使用 CSV，下载名必须带 `-mock.csv`，real 模式仍为 XLSX。

- [ ] **Step 8: 验证导出链路**

```powershell
cd erp-web
npm test -- --run tests/request.test.ts tests/export.test.ts
npx playwright test -c playwright.real.config.ts -g 'download'
```

Expected: PASS；每次点击只有一个请求，401/timeout 行为与 JSON 请求一致。

---

## Phase 4: 后端边界、数据库演进与界面可用性

### Task 10: 将统一状态 enum 扩展到主数据并加固审计记录

**Files:**
- Modify: `erp-server/src/main/java/com/example/erp/customer/dto/CustomerRequest.java`
- Modify: `erp-server/src/main/java/com/example/erp/supplier/dto/SupplierRequest.java`
- Modify: `erp-server/src/main/java/com/example/erp/system/dto/SysUserRequest.java`
- Modify: `erp-server/src/main/java/com/example/erp/customer/service/impl/CustomerServiceImpl.java`
- Modify: `erp-server/src/main/java/com/example/erp/supplier/service/impl/SupplierServiceImpl.java`
- Modify: `erp-server/src/main/java/com/example/erp/system/service/impl/SysUserServiceImpl.java`
- Modify: `erp-server/src/main/java/com/example/erp/customer/controller/CustomerController.java`
- Modify: `erp-server/src/main/java/com/example/erp/supplier/controller/SupplierController.java`
- Modify: `erp-server/src/main/java/com/example/erp/system/controller/SysUserController.java`
- Modify: `erp-server/src/main/java/com/example/erp/sales/controller/SalesOrderController.java`
- Modify: `erp-server/src/main/java/com/example/erp/purchase/controller/PurchaseOrderController.java`
- Modify: `erp-server/src/main/java/com/example/erp/production/controller/ProductionOrderController.java`
- Create: `erp-server/src/main/java/com/example/erp/audit/AuditAction.java`
- Create: `erp-server/src/main/java/com/example/erp/audit/AuditTargetResolver.java`
- Create: `erp-server/src/main/java/com/example/erp/audit/AuditContext.java`
- Create: `erp-server/src/main/java/com/example/erp/audit/AuditLogWriter.java`
- Modify: `erp-server/src/main/java/com/example/erp/audit/AuditLogFilter.java`
- Modify: `erp-server/src/main/java/com/example/erp/config/SecurityConfig.java`
- Modify: `erp-server/src/main/java/com/example/erp/common/GlobalExceptionHandler.java`
- Create: `erp-server/src/test/java/com/example/erp/audit/AuditAndStatusIntegrationTest.java`

**Audit action codes:**

```text
sales.create sales.update sales.delete sales.approve sales.ship
purchase.create purchase.update purchase.delete purchase.approve purchase.receive
inventory.stock_in inventory.stock_out
production.create production.update production.delete production.release
production.start production.pause production.complete
finance.receive
customer.create customer.update customer.delete customer.status_change
supplier.create supplier.update supplier.delete supplier.status_change
user.create user.update user.delete user.status_change user.role_change user.password_reset
auth.login auth.change_password
```

`ActiveStatus` 是 enum：

```java
public enum ActiveStatus { ACTIVE, DISABLED }
```

DTO 中 status 允许省略并由 Service 默认成 `ACTIVE`；提供值时 Jackson 只接受两个 enum 名称。Service 持久化使用 `status.name()`。

客户、供应商、用户手机号 DTO 使用与前端一致的正则：大陆手机号 `^1[3-9]\d{9}$` 或座机 `^0\d{2,3}-?\d{7,8}$`。`GlobalExceptionHandler` 将无效 enum 的 `HttpMessageNotReadableException` 归一为 HTTP 400，并给出允许值，不落入 500 fallback。

- [ ] **Step 1: 写非法状态失败测试**

客户、供应商、用户的 create/update 请求分别提交 `UNKNOWN`，断言 HTTP 400、中文错误、数据库记录未改变；enable/disable 路由继续使用服务端固定 enum，不接收任意状态请求体。

- [ ] **Step 2: 写审计失败测试**

覆盖成功更新 target ID、创建后 target ID、校验失败 400、权限失败 403、登录失败 401；断言 action 稳定、detail 有状态码且不含密码、Authorization、JWT。

- [ ] **Step 3: 运行失败测试**

```powershell
cd erp-server
mvn -Dtest=AuditAndStatusIntegrationTest test
```

Expected: FAIL，当前状态是任意字符串，audit target_id 为空且 action 为原始 HTTP 文本。

- [ ] **Step 4: 实现类型化状态**

`CustomerRequest`、`SupplierRequest` 和 `SysUserRequest` 统一使用 Task 4 创建的 `ActiveStatus`；Service 只持久化 `status.name()`。JSON 错误必须指明允许值 `ACTIVE, DISABLED`。

- [ ] **Step 5: 将 Audit filter 改为 try/catch/finally 记录**

保存原始异常并继续抛出，不吞掉业务错误；审计写入失败只记录脱敏 warn，不阻断原请求。

- [ ] **Step 6: 实现显式路由表和 target 解析**

`AuditTargetResolver` 用 HTTP method + PathPattern 映射 action；路径中的数字 ID 写入 target_id。`AuditContext` 提供 `setTargetId(Long)`、`getTargetId()`、`clear()`；销售、采购、生产、客户、供应商、用户的 create Controller 在 Service 返回后调用 `setTargetId(created.id())`，库存 stock-in/stock-out Controller 使用返回商品的 ID，filter 的 finally 中读取并清理，禁止 ThreadLocal 泄漏到下一请求。全计划只使用 `AuditContext`，不再并存 request attribute 方案。

- [ ] **Step 7: 固定过滤器顺序和独立写入事务**

在 `SecurityConfig` 明确审计过滤器相对于 JWT/认证过滤器的顺序，使登录失败、JWT 认证失败、403、校验异常和业务异常都进入审计出口。`AuditLogWriter` 使用 `REQUIRES_NEW`，审计失败不得回滚原业务事务，也不得覆盖原响应状态。

`AuditLogFilter` 只通过 Spring Security filter chain 注册；为同一个 bean 增加 disabled 的 `FilterRegistrationBean`，避免 Servlet 容器自动注册后又在 Security chain 中执行第二次。测试断言每个请求最多新增一条审计记录。

- [ ] **Step 8: 实现结构化脱敏策略**

审计 detail 只保存状态码、异常类别、业务错误码和不含请求体的摘要；禁止存储 password、Authorization、Cookie、token、完整 SQL。

- [ ] **Step 9: 验证状态和审计**

```powershell
cd erp-server
mvn -Dtest=AuditAndStatusIntegrationTest test
```

Expected: PASS；成功和失败写操作均可追踪，敏感信息为零匹配。

### Task 11: 分阶段引入受控 Flyway 版本机制并补齐 SalesOrderItem 时间戳

**Files:**
- Modify: `erp-server/pom.xml`
- Modify: `erp-server/src/main/resources/application.yml`
- Modify: `erp-server/src/test/resources/application.yml`
- Create: `erp-server/src/main/resources/db/migration/V1__baseline_schema.sql`
- Create: `erp-server/src/main/resources/db/migration/V2__sales_order_item_timestamps.sql`
- Modify: `erp-server/src/main/java/com/example/erp/sales/entity/SalesOrderItem.java`
- Create: `erp-server/src/test/java/com/example/erp/migration/FlywayMigrationMySqlTest.java`
- Modify: `sql/schema.sql`
- Modify: `docker-compose.yml`
- Modify: `.env.example`
- Modify: `README.md`

**Migration safety design:**

- `application.yml` 默认 `spring.flyway.enabled=${FLYWAY_ENABLED:false}`。
- `docker-compose.yml` backend 默认 `FLYWAY_ENABLED: "false"`，因此重新启动现有服务也不会自动执行 DDL。
- `erp-server/src/test/resources/application.yml` 保持普通 H2 测试关闭 Flyway；只有 `FlywayMigrationMySqlTest` 的动态属性在一次性 MySQL Testcontainer 中启用。
- `V1__baseline_schema.sql` 固化迁移前结构，不包含 `sales_order_item.created_at/updated_at`；空数据库依次执行 V1、V2。
- `sql/schema.sql` 在 V2 通过一次性数据库验证后更新为迁移后的最终结构，使新 Compose volume 的初始化结果与 Flyway latest 一致。
- 现有非空数据库启用时使用 `baseline-on-migrate=true`、`baseline-version=1`，随后才执行 V2。
- Steps 1-6 构成不受持久数据库审批阻塞的准备阶段，只修改依赖、配置、migration、测试和最终 schema，并只在一次性 MySQL 中验证；此阶段不执行当前持久库 DDL、不修改/部署读取新列的实体。
- Steps 7-10 构成持久阶段。该阶段的备份、镜像构建、V2 执行、必要回滚、实体变更和源代码当前态部署必须受本轮单独批准范围约束。
- 发布顺序必须是“先迁移数据库，后部署读取/写入新列的实体代码”。V2 未获批准前只准备 migration、测试和 `sql/schema.sql`，不得把继承 `BaseEntity` 的 `SalesOrderItem` 构建进当前 Compose backend，也不得执行 `docker compose up --build`。
- 若用户不批准持久库 V2，Task 11 持久阶段停在审批门禁；P2-04 和持久 Compose 源码验证保持未完成，最终报告必须这样写。Task 12、Task 13 和 Task 14 的非持久库工作继续执行。

**V2 forward SQL:**

```sql
ALTER TABLE sales_order_item
  ADD COLUMN created_at DATETIME NULL AFTER amount,
  ADD COLUMN updated_at DATETIME NULL AFTER created_at;

UPDATE sales_order_item soi
JOIN sales_order so ON so.id = soi.order_id
SET soi.created_at = so.created_at,
    soi.updated_at = so.updated_at
WHERE soi.created_at IS NULL OR soi.updated_at IS NULL;

ALTER TABLE sales_order_item
  MODIFY created_at DATETIME NOT NULL,
  MODIFY updated_at DATETIME NOT NULL;
```

**Bounded persistent rollback, only after separate explicit approval:**

回滚本身也是高风险持久数据库操作，不能沿用 forward migration 的批准。执行前必须再次展示当前 schema/history/业务行数、将停止或回退的 backend 镜像、精确 SQL、备份路径、预期影响行数和恢复方案，并获得单独确认。先停止或回退所有要求 `sales_order_item.created_at/updated_at` 的代码，再在以下两个互斥方案中选择一个：

1. 恢复已验证的 pre-V2 全库备份，且备份必须包含 V2 前的 `flyway_schema_history` 状态；恢复后执行下述只读验证。
2. 仅对已确认成功应用 V2、history 中恰好一条 successful version `2` 且 baseline version `1` 仍存在的数据库执行下述 bounded rollback。任何前置计数不符合预期都停止，不扩大 `DELETE` 或 `ALTER TABLE` 范围。

```sql
SELECT COUNT(*) AS sales_order_item_rows_before_rollback FROM sales_order_item;
SELECT COUNT(*) AS v2_columns_before_rollback
FROM information_schema.columns
WHERE table_schema = DATABASE()
  AND table_name = 'sales_order_item'
  AND column_name IN ('created_at', 'updated_at');
SELECT COUNT(*) AS successful_v2_rows_before_rollback
FROM flyway_schema_history
WHERE version = '2' AND success = 1;
SELECT COUNT(*) AS baseline_v1_rows_before_rollback
FROM flyway_schema_history
WHERE version = '1' AND type = 'BASELINE' AND success = 1;

ALTER TABLE sales_order_item
  DROP COLUMN updated_at,
  DROP COLUMN created_at;

DELETE FROM flyway_schema_history
WHERE version = '2' AND success = 1;
SELECT ROW_COUNT() AS deleted_successful_v2_rows;
```

Expected: rollback 前业务行数已留存、V2 列数为 `2`、successful V2 行数为 `1`、baseline V1 行数为 `1`；`deleted_successful_v2_rows` 必须为 `1`。随后只读验证 V2 两列计数为 `0`、successful version `2` 行数为 `0`、baseline version `1` 行仍为 `1`、`sales_order_item` 行数与 rollback 前一致，并在旧版 backend 启动后验证健康检查。任一结果不符立即停止并使用已验证备份恢复，不执行宽泛 history 删除或 Flyway `repair` 替代精确回滚。

#### Task 11 准备阶段（Steps 1-6，无持久库 DDL/实体部署）

- [ ] **Step 1: 添加 Flyway 和 Testcontainers 测试依赖**

使用官方 `org.flywaydb:flyway-core`、MySQL database module和 test-scope `org.testcontainers:mysql`；版本由 Spring Boot dependency management 或一个明确 property 管理，不使用 floating version。

- [ ] **Step 2: 写一次性 MySQL 失败测试**

在同一个测试类覆盖两个彼此独立的无 volume MySQL container 场景：

1. 空库直接 `migrate()`，断言依次执行 V1、V2，插入订单明细后 timestamps 非空，`flyway.validate()` 成功。
2. 先把 V1 SQL 作为“历史非空库”加载并插入无时间戳的订单明细，不创建 `flyway_schema_history`；再用 `baselineOnMigrate=true/baselineVersion=1` 执行 migrate，断言 history 中存在 baseline 1 和成功 V2，旧明细回填为所属订单的 createdAt/updatedAt。

- [ ] **Step 3: 运行失败测试**

```powershell
cd erp-server
mvn -Dtest=FlywayMigrationMySqlTest test
```

Expected: FAIL，Flyway 配置和 migration 尚不存在。

- [ ] **Step 4: 创建 V1、V2 和新库最终 schema**

V1 只包含迁移前 schema，不写开发账号密码；V2 使用上述 SQL。V2 验证通过后同步修改 `sql/schema.sql` 的最终列定义。此步骤不修改 `SalesOrderItem.java`，保持当前后端仍兼容未迁移持久库。

- [ ] **Step 5: 保持持久库 migration 关闭**

```powershell
Select-String -Path erp-server/src/main/resources/application.yml,docker-compose.yml -Pattern 'FLYWAY_ENABLED.*false'
```

Expected: 两处都明确默认 false。

- [ ] **Step 6: 在一次性数据库验证 migration**

```powershell
cd erp-server
mvn -Dtest=FlywayMigrationMySqlTest test
```

Expected: PASS；两个场景均通过，容器退出后数据销毁，不接触 Compose 的 `mysql_data_utf8`。

完成 Step 6 后向逐任务检查点台账追加 `Task 11 preparation` 记录。此记录允许 Task 12、Task 13 和 Task 14 的非持久库工作继续，但不得将 Task 11、P2-04 或 source-current Compose 标记为完整。

#### Task 11 持久阶段（Steps 7-10，单独审批）

- [ ] **Step 7: 到达持久 MySQL 审批门禁后停止**

在任何实际执行前展示：

```sql
SELECT COUNT(*) AS sales_order_item_rows FROM sales_order_item;
SELECT VERSION();
SELECT COUNT(*) FROM information_schema.columns
WHERE table_schema = DATABASE()
  AND table_name = 'sales_order_item'
  AND column_name IN ('created_at','updated_at');
```

同时展示备份命令：

```powershell
docker compose exec -T mysql sh -lc 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysqldump -u root --single-transaction --routines --triggers erp' > erp-before-v2.sql
if ($LASTEXITCODE -ne 0) { throw '数据库备份命令失败' }
$backup = Get-Item erp-before-v2.sql
if ($backup.Length -le 0) { throw '数据库备份文件为空' }
if (-not (Select-String -Path $backup.FullName -SimpleMatch 'CREATE TABLE `sales_order_item`' -Quiet)) { throw '备份文件缺少 sales_order_item 定义' }
```

说明 `ALTER TABLE` 可能持有 metadata lock；展示上述 forward SQL、history-aware rollback 和备份/恢复方案。未获得明确确认，不运行备份命令、不构建 migration image、不设置 `FLYWAY_ENABLED=true`、不执行 V2。

- [ ] **Step 8: 获批后先执行并验证持久库 V2**

只有获得本轮单独确认后，才备份并构建“已含 Flyway、尚未修改 SalesOrderItem 实体”的 migration image，然后执行：

```powershell
docker compose build backend
docker compose run -d --name erp-flyway-v2 --no-deps -e FLYWAY_ENABLED=true -e SERVER_PORT=0 backend
docker logs erp-flyway-v2
docker stop erp-flyway-v2
docker rm erp-flyway-v2
```

日志必须包含 Flyway baseline/migrate 成功和 Spring 启动成功；随后用只读 SQL 验证 history 为 baseline 1 + success V2、两列均为 NOT NULL、旧行无 null、订单明细行数迁移前后相等。任何验证失败都停止实体代码部署；若需要回滚，先按上面的独立高风险回滚门禁重新展示并获批。镜像构建、migration container 和 DDL 属于同一个已说明的 forward 高风险审批动作，不能把早先的“允许启动服务”或 forward migration 批准当成回滚授权。

- [ ] **Step 9: 数据库验证成功后再修改、测试并部署实体代码**

`SalesOrderItem` 改为继承 `BaseEntity`，删除重复 `id` 字段，使用现有 `MybatisPlusConfig` 的 `MetaObjectHandler` 自动填充 createdAt/updatedAt。随后运行销售创建/更新集成测试和全量 Maven 测试；只有这些测试通过，且本轮审批范围明确包含 backend rebuild/deployment，才执行 `docker compose up -d --build backend`（不删除 volume），再验证 backend health。若批准仅覆盖 V2 DDL，不覆盖镜像重建/部署，则实体源码可以准备和测试，但 source-current 部署与 Compose 验证继续记为待批准、未执行。

只有数据库验证、实体测试和获批部署全部成功，才能在检查点中把 Task 11 持久阶段、P2-04 和 source-current Compose 前置条件记录为满足；否则逐项保留未验证状态。

- [ ] **Step 10: 记录追加型时间戳例外**

在 README 和 42 章审计中明确：`inventory_transaction`、`sys_audit_log` 是 append-only 记录，只要求 `created_at`，不增加无业务含义的 `updated_at`；`sales_order_item` 是可随订单更新重建的明细，因此补齐两列。

### Task 12: 完成 Header 行为、可访问名和统一 busy/disabled 状态

**Files:**
- Modify: `erp-web/src/components/layout/AppHeader.vue`
- Modify: `erp-web/src/components/layout/AppSidebar.vue`
- Modify: `erp-web/src/router/index.ts`
- Modify: `erp-web/src/stores/auth.ts`
- Modify: `erp-web/src/api/adapter.ts`
- Modify: `erp-web/src/components/common/BusinessTablePage.vue`
- Modify: `erp-web/src/components/common/RecordDrawer.vue`
- Modify: `erp-web/src/views/finance/receivables.vue`
- Modify: `erp-web/src/views/reports/sales.vue`
- Create: `erp-web/tests/accessibility-and-busy.test.ts`
- Extend: `erp-web/e2e/visual-matrix.spec.ts`

**Required behavior:**

- 折叠侧栏按钮、搜索按钮、通知按钮、全屏按钮和用户菜单均有稳定中文 accessible name。
- Header 全局搜索不再只弹消息：输入关键字后展示可访问路由结果，选择后跳转对应页面；未匹配展示 Empty，不伪造业务记录搜索。
- 用户菜单真实支持“个人信息摘要”“修改密码”和“退出登录”；修改密码复用现有 `/api/auth/change-password`，不扩展没有后端契约的资料编辑。
- 通知若没有后端数据，明确显示空列表，不显示静态未读数字。
- 所有保存、删除、状态动作、导出、收款按钮在请求中 disabled/loading，防止重复提交。
- 应收统计使用 Skeleton/Error；报表 details 使用 EmptyState。

- [ ] **Step 1: 写 accessible name 失败测试**

按 role/name 查询所有 icon-only button；断言可通过键盘 Tab 聚焦，Enter/Space 触发预期行为。

- [ ] **Step 2: 写 Header 搜索失败测试**

输入“销售订单”，断言出现 `/sales/orders` 结果并可跳转；输入不存在文字，断言显示“暂无匹配页面”，不只弹 `ElMessage`。

- [ ] **Step 3: 写 busy 双击失败测试**

对保存、删除、审核、导出、收款各模拟 pending Promise，快速点击两次，断言 adapter 只调用一次。

- [ ] **Step 4: 运行失败测试**

```powershell
cd erp-web
npm test -- --run tests/accessibility-and-busy.test.ts
```

Expected: FAIL，当前部分图标缺名、Header 为消息占位、并发状态不完整。

- [ ] **Step 5: 实现路由级全局搜索**

搜索索引来自 router meta 和菜单配置，返回页面标题、模块名和 route；不引入后端全文检索，不改变原型头部尺寸。

- [ ] **Step 6: 实现请求级 busy map**

通用页按 `actionKey:recordId` 保存 in-flight 状态，抽屉按 save 保存，导出按页面保存；`try/finally` 必须恢复。

- [ ] **Step 7: 补齐 Loading/Empty/Error**

应收统计请求失败显示可重试 alert；报表明细 total 0 使用 `EmptyState`；所有 loading 占位保持固定高度，避免布局跳动。

- [ ] **Step 8: 验证可用性**

```powershell
cd erp-web
npm test -- --run tests/accessibility-and-busy.test.ts
npx playwright test e2e/visual-matrix.spec.ts -g 'names|keyboard|actions'
```

Expected: PASS；无重复请求，关键控件都有稳定名称和键盘路径。

---

## Phase 5: 补齐真实 API 浏览器闭环

### Task 13: 为七类缺失业务增加 real-adapter E2E

**Files:**
- Modify: `erp-web/e2e/real-adapter.spec.ts`
- Create: `erp-web/e2e/fixtures/real-api.ts`
- Modify: `erp-web/playwright.real.config.ts`
- Modify: `erp-server/src/test/resources/data-test.sql`

**Isolation:**

- 继续使用 H2-backed real API profile，不写当前持久 MySQL。
- suite 保持 `mode: 'serial'`。
- 每条测试使用时间戳/随机短后缀生成唯一业务名，并在测试结束后通过已存在的安全 API 清理；无法清理的状态记录由测试 profile 重启销毁。
- monitor 收集 pageerror、console error 和意外 4xx/5xx；预期错误必须在断言窗口内显式豁免。

- [ ] **Step 1: 抽取登录、监控和唯一数据 fixture**

```ts
export async function loginAs(page: Page, role: 'admin' | 'report_viewer'): Promise<void>
export function monitorUnexpectedIssues(page: Page): IssueMonitor
export function uniqueName(prefix: string): string
```

- [ ] **Step 2: 增加采购审核/收货流程**

新增采购单，刷新后仍存在；审核到 `PENDING_RECEIVE`，收货到 `RECEIVED`；第二次收货被拒绝且状态不变。

- [ ] **Step 3: 增加库存入库/出库流程**

记录初始可用库存，入库 3、出库 2、刷新后精确增加 1；尝试超额出库，断言错误且数量不变。

- [ ] **Step 4: 增加生产全状态流程**

新增 -> 下达 -> 开始 -> 暂停 -> 恢复 -> 完成；每一步刷新并断言只显示当前允许的按钮，完成后编辑/删除/动作均隐藏。

- [ ] **Step 5: 增加应收 0.01 收款流程**

选择未收金额至少 1 的账款，收款 0.01，刷新后 received 增加 0.01、outstanding 减少 0.01；超额收款返回业务错误且数值不变。

- [ ] **Step 6: 增加客户和供应商流程**

分别新增、编辑、停用、启用、刷新；对已被业务单据引用的记录删除，断言 409 文案和记录仍存在。

- [ ] **Step 7: 增加用户角色/状态/密码流程**

使用两个独立 browser context：管理员 context 创建角色为 `REPORT_VIEWER` 的用户，用户 context 登录后只能看到 Dashboard/报表；管理员停用该用户后，用户 context 的旧 token 下一次 API 请求必须失效；管理员重置密码后再用新 context 和默认密码登录成功。保持单角色行为。

- [ ] **Step 8: 增加标签与动态 Lookup 断言**

新建客户/供应商后打开相应订单抽屉，断言无需重新构建即可出现在 options；查看详情断言显示名称而不是 ID。

- [ ] **Step 9: 串行运行 real E2E**

```powershell
cd erp-web
npm run test:e2e:real
```

Expected: 全部通过；七类流程均有 create/change/reload/error-path 证据，unexpected issues 为空。

---

## Phase 6: 十页高保真视觉验收

### Task 14: 建立原型裁剪、manifest 和 30 视口对比

**Files:**
- Create: `docs/audits/visual-baseline-manifest.json`
- Create: ten source crops under `erp-web/e2e/baselines/source/` named `dashboard.png`, `sales-orders.png`, `purchase-orders.png`, `inventory-list.png`, `production-orders.png`, `finance-receivables.png`, `reports-sales.png`, `customers.png`, `suppliers.png`, `system-users.png`
- Create: the same ten filenames under `erp-web/e2e/baselines/reference/1600x900/`
- Create: the same ten filenames under `erp-web/e2e/baselines/reference/1920x1080/`
- Create: the same ten filenames under `erp-web/e2e/baselines/reference/390x844/`
- Create: `erp-web/scripts/extract-prototype-baselines.ps1`
- Modify: `erp-web/e2e/visual-matrix.spec.ts`
- Modify: `erp-web/e2e/compose-smoke.spec.ts`
- Modify: `erp-web/playwright.config.ts`
- Modify: `erp-web/playwright.real.config.ts`
- Modify: `erp-web/playwright.compose.config.ts`
- Modify: `erp-web/src/mock/seed.ts`
- Modify: `erp-web/src/layouts/DefaultLayout.vue`
- Modify: `erp-web/src/components/layout/AppHeader.vue`
- Modify: `erp-web/src/components/layout/AppSidebar.vue`
- Modify: `erp-web/src/components/common/BusinessTablePage.vue`
- Modify: `erp-web/src/components/common/RecordDrawer.vue`
- Modify: `erp-web/src/assets/styles/index.css`
- Modify: `erp-web/src/views/dashboard/index.vue`
- Modify: `erp-web/src/views/sales/orders.vue`
- Modify: `erp-web/src/views/purchase/orders.vue`
- Modify: `erp-web/src/views/inventory/list.vue`
- Modify: `erp-web/src/views/production/orders.vue`
- Modify: `erp-web/src/views/finance/receivables.vue`
- Modify: `erp-web/src/views/reports/sales.vue`
- Modify: `erp-web/src/views/customers/index.vue`
- Modify: `erp-web/src/views/suppliers/index.vue`
- Modify: `erp-web/src/views/system/users.vue`

**Source rectangles for the 1536x1024 overview:**

| Route | x | y | width | height |
|---|---:|---:|---:|---:|
| `/dashboard` | 7 | 4 | 580 | 405 |
| `/sales/orders` | 594 | 4 | 539 | 365 |
| `/purchase/orders` | 1138 | 4 | 391 | 365 |
| `/inventory/list` | 8 | 420 | 503 | 266 |
| `/production/orders` | 520 | 420 | 529 | 266 |
| `/finance/receivables` | 1060 | 420 | 469 | 266 |
| `/reports/sales` | 8 | 723 | 391 | 258 |
| `/customers` | 409 | 723 | 364 | 258 |
| `/suppliers` | 779 | 723 | 349 | 258 |
| `/system/users` | 1137 | 723 | 392 | 258 |

这些矩形只截取页面画面，不包含下方序号标题。脚本提取后必须人工查看十张图，确认没有切入邻页或标题；如源图像素检查证明边界差 1-2px，只允许修正 manifest 中对应矩形并记录修正前后值，不改变验收阈值。

**Manifest shape:**

```json
{
  "source": "b5435616-2a4b-4d72-bb79-d9b259e699c7.png",
  "sourceSize": { "width": 1536, "height": 1024 },
  "threshold": 0.2,
  "maxDiffPixelRatio": 0.08,
  "viewports": [
    { "width": 1600, "height": 900 },
    { "width": 1920, "height": 1080 },
    { "width": 390, "height": 844 }
  ],
  "pages": [
    {
      "route": "/dashboard",
      "name": "dashboard",
      "sourceRect": { "x": 7, "y": 4, "width": 580, "height": 405 },
      "contentRect": { "x": 0, "y": 0, "width": 580, "height": 405 },
      "captureMode": "viewport",
      "rootSelector": "[data-testid='app-shell']",
      "references": {
        "1600x900": "erp-web/e2e/baselines/reference/1600x900/dashboard.png",
        "1920x1080": "erp-web/e2e/baselines/reference/1920x1080/dashboard.png",
        "390x844": "erp-web/e2e/baselines/reference/390x844/dashboard.png"
      },
      "referenceKind": {
        "1600x900": "prototype-normalized-cover-top-left",
        "1920x1080": "prototype-normalized-cover-top-left",
        "390x844": "approved-responsive-golden"
      },
      "requiredLandmarks": [".app-sidebar", ".app-header", ".dashboard-page"],
      "allowedDynamicMasks": []
    }
  ]
}
```

- [x] **Step 1: 建立稳定截图根节点和捕获方式**

`DefaultLayout.vue` 的 `.app-shell` 增加 `data-testid="app-shell"`。视觉测试固定用 viewport screenshot（`fullPage: false`）捕获精确的 1600x900、1920x1080、390x844 画面；root selector 只用于检查布局根节点存在和无裁切，不对超出 viewport 的 element 做隐式全高截图。

- [x] **Step 2: 实现确定性裁剪与桌面归一化脚本**

脚本读取 manifest rectangle，从原图输出十张 PNG；不使用 AI 重绘、不加滤镜、不改变原型内容。使用 Windows PowerShell/.NET `System.Drawing.Bitmap.Clone`，不为一次性裁剪引入前端运行时依赖。核心实现形态固定为：

```powershell
Add-Type -AssemblyName System.Drawing
$source = [System.Drawing.Bitmap]::FromFile((Resolve-Path '../b5435616-2a4b-4d72-bb79-d9b259e699c7.png'))
$rect = [System.Drawing.Rectangle]::new($page.sourceRect.x, $page.sourceRect.y, $page.sourceRect.width, $page.sourceRect.height)
$crop = $source.Clone($rect, $source.PixelFormat)
$crop.Save($sourceCropPath, [System.Drawing.Imaging.ImageFormat]::Png)
$canvas = New-Object System.Drawing.Bitmap($targetWidth, $targetHeight)
$graphics = [System.Drawing.Graphics]::FromImage($canvas)
$scale = [Math]::Max($targetWidth / $crop.Width, $targetHeight / $crop.Height)
$drawWidth = [int][Math]::Ceiling($crop.Width * $scale)
$drawHeight = [int][Math]::Ceiling($crop.Height * $scale)
$graphics.DrawImage($crop, 0, 0, $drawWidth, $drawHeight)
$canvas.Save($desktopReferencePath, [System.Drawing.Imaging.ImageFormat]::Png)
$graphics.Dispose()
$canvas.Dispose()
$crop.Dispose()
$source.Dispose()
```

桌面归一化算法固定为等比 `cover`、左上锚点、右侧/底部溢出裁切；不允许非等比拉伸。脚本为每页生成原始 source crop 和 1600x900、1920x1080 两张 prototype-normalized reference，共 30 个源/桌面文件。

- [x] **Step 3: 生成并人工查看源图和桌面参考图**

```powershell
cd erp-web
powershell -ExecutionPolicy Bypass -File scripts/extract-prototype-baselines.ps1
```

Expected: 10 张 source crop 非空且尺寸与矩形表一致；20 张桌面 reference 尺寸精确匹配对应 viewport，页面边界完整。

- [x] **Step 4: 为每页定义不可遮罩 landmarks**

manifest 必须列出侧栏、Header、页面标题、筛选字段、主按钮、表头/KPI、图表区域。动态 mask 默认为空；只有时间戳等无法固定的数据可增加 mask，并写明 CSS locator 和原因。

- [x] **Step 5: 固定浏览器环境并扩展视觉矩阵到 1920**

现有 1600 和 390 循环增加 1920；每个视口检查 document 无横向溢出、局部容器无裁切、文本不遮挡、canvas 非空、控制台/pageerror 为空。

三个 Playwright config 固定 `locale: 'zh-CN'`、`timezoneId: 'Asia/Shanghai'`、`colorScheme: 'light'`、`reducedMotion: 'reduce'`，视觉 suite 使用 `workers: 1`。Mock seed 固定日期和排序；截图前等待 `document.fonts.ready`、Element Plus loading 消失、CSS 动画关闭、ECharts canvas 连续两帧内容一致。

- [x] **Step 6: 建立移动端派生基准和参考截图对比**

源原型只有桌面布局，没有独立移动端原型。1600/1920 直接使用 prototype-normalized reference；390 先按原型模块顺序、文案、颜色、间距和交互做人工逐页核对，在结构检查全部通过后把经过审查的 390 viewport screenshot 固化为 `approved-responsive-golden`。三种 reference 后续都使用相同固定参数调用 `toHaveScreenshot`；不得拉伸任意空白，不遮罩导航、标题、筛选、表格列、KPI、图表几何和主操作。

因此最终结论必须写成“桌面原型像素对比 + 移动端原型一致性与回归基准”；没有独立移动端原型时，不把 390 结果描述成来源于移动原型的 1:1 像素证明。若以后提供移动原型，只替换 390 reference，不放宽阈值。

参考、实际和差异文件目录固定为：

```text
erp-web/e2e/baselines/reference/
erp-web/test-results/visual/actual/
erp-web/test-results/visual/diff/
```

截图文件位于对应 viewport 目录并使用页面名，例如 `reference/1600x900/dashboard.png`；每个 manifest page 都必须提供 `sourceRect`、`contentRect`、`captureMode`、`rootSelector`、三个 references 和 `requiredLandmarks`。Playwright `snapshotPathTemplate` 指向 `e2e/baselines/reference/{arg}`，actual/diff 继续写入 test-results。

- [x] **Step 7: 先运行结构检查再修 UI**

```powershell
cd erp-web
npx playwright test e2e/visual-matrix.spec.ts
```

Expected first run: 允许截图差异失败，但不得有测试基础设施错误。根据差异修改 Task 14 文件清单中对应页面、布局、共享组件或全局样式，不改阈值。

- [x] **Step 8: 按页面逐张关闭差异**

顺序固定为 Dashboard、销售、采购、库存、生产、应收、报表、客户、供应商、用户。每页三个视口通过后再进入下一页，避免全局 CSS 来回漂移。

- [x] **Step 9: 验证 Mock 十页 30 视口**

```powershell
cd erp-web
npm run test:e2e -- e2e/visual-matrix.spec.ts
```

Expected: 10 页 x 3 视口全部通过固定阈值和结构检查。

2026-08-15 状态：Steps 1-9 已完成。最终 Mock 视觉矩阵 `33/33`、Vitest `87/87`、`vue-tsc` 和生产构建通过；source `10`、reference `30`、actual `30`、diff `0`。Step 10 仍受 Compose/镜像与持久环境审批门禁约束，未执行。

- [ ] **Step 10: 验证 Compose 真实数据结构**

若当前容器镜像已对应本轮源代码，直接运行；若需要 `docker compose up --build`，先说明会重建镜像但不删除 volume，并获得用户对重建动作的确认。

```powershell
cd erp-web
npm run test:e2e:compose
```

Expected: 真实 API 页面无空白图表、裁切、溢出和控制台错误。Compose 测试不把动态真实数据做无意义的像素断言，但必须复用结构 landmarks。

---

## Phase 7: 文档、全量验证与 42 章复审

### Task 15: 更新运行文档并执行最终交付门禁

**Files:**
- Modify: `README.md`
- Modify: `docs/audits/2026-08-14-plan-compliance-audit.md`
- Modify: `docs/audits/2026-08-14-remediation-checkpoints.md`
- Create: `docs/audits/2026-08-14-remediation-verification.md`
- Modify: `docs/superpowers/plans/2026-08-14-erp-comprehensive-remediation-v2.md`

- [x] **Step 1: 更新 README 当前事实**

README 必须说明：动态 lookup 路由、报表四 KPI 决策、`/api/reports/sales/export`、Mock 与 real 导出差异、Flyway 默认关闭和审批门禁、三套 E2E 必须串行、十页视觉命令、MySQL 专用测试环境变量。

- [x] **Step 2: 运行后端普通测试**

```powershell
cd erp-server
mvn test
```

Expected: exit 0，zero failures/errors；明确记录测试总数和任何基于环境条件的 skips。

- [ ] **Step 3: 单独运行 MySQL 原子回归和 migration 测试**

2026-08-15 状态：未获持久 MySQL 与 Docker/Testcontainers 批准，本步骤未执行。普通 Maven 中两类专项测试各 3 项均按门禁 skipped，不视为本步骤通过。

```powershell
cd erp-server
$compose = docker compose -f ../docker-compose.yml config --format json | ConvertFrom-Json
$env:MYSQL_TEST_URL = 'jdbc:mysql://127.0.0.1:3306/erp?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&useSSL=false'
$env:MYSQL_TEST_USERNAME = $compose.services.mysql.environment.MYSQL_USER
$env:MYSQL_TEST_PASSWORD = $compose.services.mysql.environment.MYSQL_PASSWORD
mvn -Dtest=AtomicUpdateMySqlRegressionTest test
Remove-Item Env:MYSQL_TEST_URL,Env:MYSQL_TEST_USERNAME,Env:MYSQL_TEST_PASSWORD
mvn -Dtest=FlywayMigrationMySqlTest test
```

Expected: 两条命令均 exit 0；Atomic 测试继续使用事务回滚，Flyway 使用一次性容器。
Atomic Surefire 摘要必须明确显示 `Tests run: 3, Failures: 0, Errors: 0, Skipped: 0`；如果仍为 skipped，本步骤失败。

- [x] **Step 4: 运行前端 unit 和 build**

```powershell
cd erp-web
npm test
npm run build
```

Expected: exit 0；记录测试文件数、测试数和 build warning。大包 warning 作为已知性能风险记录，不在本计划中通过无关重构解决。

- [ ] **Step 5: 串行运行三套 E2E**

2026-08-15 状态：Mock `37/37` 与隔离 H2 real-adapter `12/12` 已按顺序通过；Compose 套件未获批准，因此本步骤保持未完成。

```powershell
cd erp-web
npm run test:e2e
npm run test:e2e:real
npm run test:e2e:compose
```

Expected: 三条命令依次 exit 0；不得并发运行。

- [ ] **Step 6: 验证服务状态**

2026-08-15 状态：本轮禁止 Docker/Compose/持久服务操作，未运行 Compose health、backend health 或 Redis PING，本步骤保持未验证。

```powershell
cd ..
docker compose ps
Invoke-RestMethod http://127.0.0.1:8080/actuator/health
docker compose exec -T redis redis-cli ping
```

Expected: 四个服务运行，MySQL/Redis/backend healthy，backend `UP`，Redis `PONG`。

- [ ] **Step 7: 验证数据库 migration 状态但不自动执行**

2026-08-15 状态：仅确认源码和 Compose 配置默认 `FLYWAY_ENABLED=false`；未连接持久 MySQL 检查 history、列或行数，V2 记为“机制已准备、持久实例未验证/未执行”。

若用户尚未批准持久库 migration，记录 `FLYWAY_ENABLED=false` 和 V2 未应用为“已准备、未执行”，不得把时间戳数据库改动描述成当前持久库已完成。若用户已另行批准并执行，记录备份文件、Flyway history、列定义和行数验证。

- [x] **Step 8: 扫描占位、硬编码和敏感信息**

```powershell
$placeholderPattern = ('TO' + 'DO|TB' + 'D|此处' + '省略|自行' + '实现|Lorem ' + 'Ipsum|implement ' + 'later|类似' + '处理')
$secretPattern = ('BEGIN PRIVATE ' + 'KEY|Bearer\s+[A-Za-z0-9_-]{20,}|pass' + 'word\s*[:=]\s*[^$\{]')
$rootFiles = Get-Item README.md,docker-compose.yml,.env.example,.gitignore
$configFiles = Get-Item `
  erp-server/pom.xml,erp-server/Dockerfile,erp-server/.dockerignore,`
  erp-web/package.json,erp-web/index.html,erp-web/nginx.conf,erp-web/Dockerfile,erp-web/.dockerignore,`
  erp-web/playwright.config.ts,erp-web/playwright.real.config.ts,erp-web/playwright.compose.config.ts,`
  erp-web/tsconfig.json,erp-web/tsconfig.app.json,erp-web/tsconfig.node.json,erp-web/vite.config.ts
$sqlSourceFiles = Get-Item sql/schema.sql,sql/permission.sql,sql/data.sql
$treeFiles = Get-ChildItem -Recurse -File docs,erp-web/src,erp-server/src
$allowedExtensions = @(
  '.md','.txt','.json','.xml','.yml','.yaml','.properties',
  '.java','.kt','.ts','.tsx','.js','.jsx','.vue','.css','.scss','.html',
  '.sql','.ps1','.sh'
)
$excludedPathPattern = '[\\/](node_modules|target|dist|test-results|playwright-report|artifacts|coverage|\.superpowers|backups?|dumps?)[\\/]'
$excludedNamePattern = '(?i)(^\.env(?:\.|$)|(^|[-_.])(backup|dump)([-_.]|$)|before-v2|\.sql\.(bak|dump)$)'
$scanFiles = $rootFiles + $configFiles + $sqlSourceFiles + $treeFiles |
  Where-Object {
    ($rootFiles.FullName -contains $_.FullName -or
      $configFiles.FullName -contains $_.FullName -or
      $sqlSourceFiles.FullName -contains $_.FullName -or
      $allowedExtensions -contains $_.Extension.ToLowerInvariant()) -and
    $_.FullName -notmatch $excludedPathPattern -and
    ($_.Name -eq '.env.example' -or $_.Name -notmatch $excludedNamePattern)
  } |
  Sort-Object FullName -Unique

$scanFiles |
  Select-String -CaseSensitive -Pattern $placeholderPattern |
  Select-Object Path,LineNumber

$scanFiles |
  Where-Object { $_.FullName -match '[\\/]erp-web[\\/]src[\\/]' } |
  Select-String -Pattern '北京科技有限公司.*上海贸易有限公司|salesMoM.*12\.5|1,234,567' |
  Select-Object Path,LineNumber

$scanFiles |
  Select-String -Pattern $secretPattern |
  Select-Object Path,LineNumber
```

扫描只允许上述 source/config/document 路径和扩展名；明确排除真实 `.env` 文件、SQL dump/backup、`.superpowers`、依赖目录、构建/测试输出、图片和二进制。三类扫描均只输出 `Path`、`LineNumber`，禁止打印匹配行内容。Expected: 无实现占位、无已知 Dashboard/lookup 硬编码、无真实密钥；README 或 `.env.example` 中明确标注的本地默认开发值按路径/行号人工审阅，不计为泄漏。

- [x] **Step 9: 在无 Git 环境生成最终变更清单**

```powershell
$rootFiles = Get-Item README.md,docker-compose.yml,.env.example,.gitignore
$sourceFiles = Get-ChildItem -Recurse -File docs,erp-web,erp-server,sql |
  Where-Object { $_.FullName -notmatch '[\\/](node_modules|target|dist|test-results|playwright-report|artifacts)[\\/]' }
$rootFiles + $sourceFiles |
  Sort-Object FullName |
  ForEach-Object { '{0}`t{1}`t{2:o}' -f $_.FullName,$_.Length,$_.LastWriteTimeUtc } |
  Set-Content -Encoding utf8 docs/audits/2026-08-14-remediation-final-file-manifest.txt
```

将其与 Task 0 清单比较，并核对 `docs/audits/2026-08-14-remediation-checkpoints.md` 从 Task 0 到 Task 15 每个任务都有一条不可覆盖记录；生成物已在命令中排除。若已经有 Git，则额外执行：

```powershell
git diff --check
git diff
git status --short
```

- [x] **Step 10: 逐章重做 42 章审计**

每一章必须引用当前文件或本轮命令证据后才能改为 `Complete`。Chapter 31 保持“推荐项未采用/待产品决策”；Chapter 4、37 可保持合理结构偏离；数据库 V2 未获批准时，Chapter 19/37 必须准确说明“机制已建立、持久实例未执行”。

- [x] **Step 11: 写最终验证报告**

`docs/audits/2026-08-14-remediation-verification.md` 使用下表格式：

| Command/Check | Date | Exit | Count | Result | Known skips/risks |
|---|---|---:|---:|---|---|

报告必须包含 30 视口视觉结果、七类 real E2E、Flyway 一次性数据库结果、逐任务检查点完整性和持久库审批状态。

- [x] **Step 12: 最终自审**

逐项确认：

```text
[x] 所有 P1/P2 都能映射到通过证据
[x] Controller 无 Entity/Map 响应
[x] 新建启用主数据无需前端 rebuild 可见
[x] REPORT_VIEWER 可分配
[x] 前端、Mock、后端状态一致
[x] 报表 page 2、empty、精确 export 路由可用
[x] 审计 target_id/action/失败路径/脱敏通过
[x] migration 未越过审批门禁
[x] 10 页 x 3 视口通过固定阈值
[ ] 三套 E2E 串行通过
[x] README 与当前事实一致
```

> **较早同日事实快照（2026-08-27，持久原子回归单独批准前）：**
> - 业务 Task 1-10、Task 12-14：当前源码、H2/前端测试、视觉矩阵与 real-adapter 验证已覆盖，现行结论见 `docs/audits/2026-08-27-erp-total-plan-code-line-audit.md`。
> - Task 11：Flyway V1-V4 代码路径与普通 H2 覆盖存在；一次性 MySQL/Testcontainers 专项已于 2026-08-27 通过（5 tests，0 failures，0 errors），持久 MySQL 原子回归仍未在本轮执行。
> - Task 15：运行文档事实收口与 Compose smoke 已于 2026-08-27 复验；`test:e2e:compose` 为 1 passed 且包含登录审计写入，`AtomicUpdateMySqlRegressionTest` 仍未获本轮明确授权，不能描述为已通过。

> **后续同日更正（2026-08-27，取得单独明确批准后）：** `AtomicUpdateMySqlRegressionTest` 已针对持久 Compose MySQL 运行并通过 3/3；每个测试在事务内写入、断言后回滚，`MYSQL_TEST_*` 环境变量随后清理。该结果及其安全边界以 `docs/audits/2026-08-27-erp-total-plan-code-line-audit.md` 的后续附录为准，不改写上方早期快照。

---

## 4. 回滚与兼容策略

| 改动 | 向后兼容 | 回滚方式 |
|---|---|---|
| VO 替换 | JSON 字段名保持，Java 内部类型改变 | 回滚对应 Controller/Service/assembler；保留测试防止密码泄漏 |
| Lookup API | 纯新增；前端移除静态 options | 前端可临时回到 Mock 动态 seed，不恢复生产硬编码 |
| 状态矩阵 | 收紧前端和 Mock，后端行为不放宽 | 回滚前端可见性代码，不回滚后端业务保护 |
| Dashboard | 去除假数据，部分指标显示暂无环比 | 回滚查询实现；禁止回滚到固定百分比 |
| 报表 export | 新增精确路由，旧 `/api/export/reports` 保留 | 下线新路由时旧路由仍可用 |
| Shared Blob | 行为统一 | 回滚到上一个 request helper，但不得保留第二套不含 401 的 Axios client |
| Audit | 记录字段语义增强，表结构不变 | 回滚 resolver/filter；原始业务请求仍不应受审计失败影响 |
| Flyway V2 | 默认不自动执行 | forward 与 rollback 分别审批；回滚前先停止依赖新列的代码，只删除两列和唯一 successful V2 history 行，保留 baseline V1，并验证 schema/history/业务行数；或恢复包含 history 状态的已验证 pre-V2 备份 |
| 视觉 CSS | 只修相关页面/共享样式 | 按页面恢复；阈值和参考图不随代码回滚而改变 |

## 5. 残余产品决策

以下项目不是本计划缺漏，实施者不得自行扩大范围：

1. 用户是否支持多角色，以及是否增加角色/权限管理页面。
2. 销售发货是否自动生成应收。
3. 采购收货是否自动增加库存并生成交易。
4. 生产完成是否自动增加成品库存或扣减原料。
5. 是否采用 ESLint/Prettier 作为强制门禁；当前功能完成不依赖该选择。

这些项目只有在用户提供明确业务规则和验收标准后，才拆分为新的独立实施计划。

## 6. 计划完成门禁

本计划文档本身合格的标准：

- 每个 P1/P2 差距都有任务、文件、测试命令和验收证据。
- 不包含任何占位标记、模糊代办语句或未定义接口。
- 所有路径对应当前仓库或明确标为 Create。
- 所有 Java/TypeScript 字段名在前后任务一致。
- 数据库 DDL 只在计划中准备，执行有独立确认门禁。
- 每个 Task 都在持久检查点台账中记录实际变更、命令结果、未验证项和数据库审批状态。
- E2E 命令明确串行。
- 视觉权威、报表 KPI 和阈值与已接受决策一致。
- 最终 42 章复审是交付门禁，而不是可选文档工作。
