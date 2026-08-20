# ERP 全量差距修复实施基线

**冻结时间：** 2026-08-14 10:38:02 +08:00  
**适用计划：** `docs/superpowers/plans/2026-08-14-erp-comprehensive-remediation-v2.md`

## 1. 基线用途与边界

- 本文只记录全量差距修复开始前的当前事实和固定验收口径，不把计划任务描述成已实现能力。
- 根目录当前不是 Git 仓库，因此实施期间使用 `docs/audits/2026-08-14-remediation-file-manifest.txt`、逐项测试输出和最终变更清单代替 Git diff 证据。
- 当前 MySQL 与 Redis 持久化 volume 不在本轮无确认操作范围内。可以编写 migration 并在一次性数据库验证，但不得未经用户再次确认对当前持久化 MySQL 执行 DDL。
- 不实现多角色编辑、角色权限管理页面，以及销售到应收、采购到库存、生产到库存的自动业务联动；这些仍是产品决策项。

## 2. 文件基线

2026-08-14 10:38:05 +08:00 生成文件清单：

- 路径：`docs/audits/2026-08-14-remediation-file-manifest.txt`
- 条目数：164
- 字段：绝对路径、文件大小、UTC 修改时间
- 排除目录：`node_modules`、`target`、`dist`、`test-results`、`playwright-report`、`artifacts`
- 不包含任何文件内容或凭据值

## 3. 服务基线

以下结果来自本轮新执行的命令：

| 时间 | 命令 | 退出码 | 结果 |
|---|---|---:|---|
| 2026-08-14 10:38:01 +08:00 | `docker compose ps` | 0 | backend、frontend、mysql、redis 均为 Up；backend、mysql、redis 为 healthy |
| 2026-08-14 10:38:02 +08:00 | `Invoke-RestMethod http://127.0.0.1:8080/actuator/health` | 0 | `{"status":"UP"}` |
| 2026-08-14 10:38:02 +08:00 | `docker compose exec -T redis redis-cli ping` | 0 | `PONG` |

当前端口绑定：frontend `127.0.0.1:5173`、backend `127.0.0.1:8080`、MySQL `127.0.0.1:3306`、Redis `127.0.0.1:6379`。

## 4. 持久数据库角色前置条件

2026-08-14 使用当前 Compose MySQL 容器执行了以下只读查询；凭据只通过容器内现有环境变量传递，未输出凭据值：

```powershell
docker compose exec -T mysql sh -lc 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysql -u root -N -B erp -e "SELECT role_code,status FROM sys_role WHERE role_code = '\''REPORT_VIEWER'\'';"'
```

结果为 `REPORT_VIEWER ACTIVE`。这证明当前持久化 MySQL 已具备可用于后续 lookup/分配验收的启用角色；没有执行 INSERT、UPDATE、DELETE、DDL、migration 或其他数据库写操作。

其他环境必须重新执行同一只读检查，不能以初始化 SQL 文件存在代替持久 volume 事实。如果角色缺失，只能先记录缺失并准备限定于 `REPORT_VIEWER` 及 `reports:sales:view` 关联的幂等 DML；执行前仍需单独展示影响范围、预期行数与回滚方案并获得明确确认。

## 5. 测试证据边界

本阶段没有重新运行 Maven、Vitest、构建或 Playwright。计划中记录的 33 个普通后端测试、9 个前端单元测试、7 个 Mock E2E、4 个 real E2E 和 1 个 Compose E2E 仅作为实施前历史基线，不是本轮修复后的通过证据。每个任务必须运行其针对性验证，最终阶段再重新运行完整测试矩阵。

## 6. 报表与视觉固定口径

可见页面以 `b5435616-2a4b-4d72-bb79-d9b259e699c7.png` 为布局、模块、KPI 名称和图表构成权威；行为、API、校验、安全和持久化以 `ERP后台管理系统_完整代码生成提示词与架构.md` 为权威。

```text
销售报表可见 KPI 顺序：销售总额、销售成本、毛利额、毛利率。
趋势图：salesAmount 柱状系列 + costAmount 折线系列。
视觉视口：1600x900、1920x1080、390x844。
截图阈值：threshold 0.20，maxDiffPixelRatio 0.08。
```

`orderCount` 与 `averageOrderValue` 只保留为后端扩展字段，不增加可见 KPI 卡片。动态区域不得随意遮罩；导航、标题、筛选、KPI、表格列、图表结构和主要操作必须参与视觉验收。

## 7. 后端状态矩阵

以下矩阵根据当前服务实现冻结，后续前端按钮、Mock 状态迁移和真实 API 必须统一使用同一规则。

| 模块 | 编辑 | 删除 | 工作流动作 |
|---|---|---|---|
| 销售 | 仅 `PENDING_REVIEW` | `PENDING_REVIEW`、`CANCELLED` | approve：`PENDING_REVIEW -> PENDING_SHIP`；ship：`APPROVED/PENDING_SHIP -> SHIPPED` |
| 采购 | 仅 `PENDING_REVIEW` | `PENDING_REVIEW`、`CANCELLED` | approve：`PENDING_REVIEW -> PENDING_RECEIVE`；receive：`APPROVED/PENDING_RECEIVE -> RECEIVED` |
| 生产 | `PENDING`、`RELEASED`、`PAUSED` | `PENDING`、`CANCELLED` | release：`PENDING -> RELEASED`；start/resume：`RELEASED/PAUSED -> IN_PROGRESS`；pause：`IN_PROGRESS -> PAUSED`；complete：`IN_PROGRESS -> COMPLETED` |
| 库存 | 无通用编辑 | 无通用删除 | stock-in、stock-out；数量必须大于 0，出库不得超过可用库存 |
| 应收 | 无通用编辑 | 无通用删除 | receive：`0.01 <= amount <= outstandingAmount`；结清后为 `PAID`，否则为 `PARTIAL` |
| 客户 | 允许编辑 | 仅无业务引用时删除 | status 目标值仅允许 `ACTIVE`、`DISABLED` |
| 供应商 | 允许编辑 | 仅无业务引用时删除 | status 目标值仅允许 `ACTIVE`、`DISABLED` |
| 用户 | 允许编辑，默认管理员受保护 | 默认管理员不可删除 | status 目标值仅允许 `ACTIVE`、`DISABLED`；默认管理员不可停用；支持重置密码 |

当前客户、供应商和用户请求尚未完整实施 status allow-list，这属于计划中的待修复差距，不能因为矩阵已冻结而视为完成。

## 8. 实施检查点

- Mock E2E、real-adapter E2E、Compose E2E 串行运行。
- 新接口需要后端测试、前端类型和至少一个消费路径验证。
- 状态、导出、审计和数据库演进均以失败路径与边界验证为完成条件。
- 每个 Task 结束后向 `docs/audits/2026-08-14-remediation-checkpoints.md` 追加实际变更文件、命令结果、未验证项和数据库审批状态，下一 Task 不得覆盖历史记录。
- 最终报告必须区分已验证、未验证、合理偏离、产品待决和剩余风险。
