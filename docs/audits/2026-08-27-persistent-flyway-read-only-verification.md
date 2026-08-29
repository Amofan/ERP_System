# Task 4 持久 Flyway 只读证据重建

**初始核验日期：** 2026-08-27（Asia/Shanghai）
**最近只读复核：** 2026-08-28（Asia/Shanghai）

## 安全边界

本附录前半重建当前持久 Compose 的只读证据；2026-08-28 另在单独授权后追加了隔离 forward/rollback/restore 与持久 V4 no-op 发布演练。只读查询脚本仍仅使用 `SELECT`、`docker inspect`、`docker compose ps` 和健康检查，路径为 `docs/audits/2026-08-27-persistent-flyway-recheck.ps1`；有写入/服务状态变化的演练由 `docs/audits/2026-08-28-flyway-release-rollback-rehearsal.ps1` 执行。

## 直接核验结果

- 备份 manifest `docs/audits/2026-08-15-persistent-environment-manifest.json` 指向的外部 SQL 备份存在；大小 `32366` 字节，SHA-256 与 manifest 匹配。本轮未读取或输出备份内容。
- `docker compose ps`：backend、MySQL 为 `healthy`；Redis、frontend 为 `Up`。
- backend 镜像 digest：`sha256:2e3de1e94a540d3e63ec79ff6c458596ebf62b97159934ff341574983e190acc`；容器环境 `FLYWAY_ENABLED=false`。
- 持久 `erp.flyway_schema_history`：4 行成功记录，顺序为 V1 `BASELINE`、V2 `SQL`、V3 `SQL`、V4 `SQL`。
- `sales_order_item.created_at` 与 `updated_at` 均为 `datetime NOT NULL`；业务行数为 `7`；两列空值行数为 `0`。
- `GET /actuator/health` 返回 `UP`；Redis `PONG`。

## 2026-08-28 复核结果

- 同一只读脚本再次以 exit 0 完成；`flyway_schema_history` 仍为成功的 V1、V2、V3、V4。
- 外部备份元数据再次只读核对：`32,366` bytes，SHA-256 与 manifest 匹配；未读取或恢复备份内容。
- `sales_order_item.created_at` 和 `updated_at` 仍为 `datetime NOT NULL`，空时间戳行数仍为 `0`；业务基线仍为 `sales_order=5`、`sales_order_item=7`、`inventory_item=5`、`product_bom=0`、`product_bom_item=0`。
- 四个 Compose 服务仍在运行，backend/MySQL 为 healthy，Actuator 为 `UP`，运行时仍为 `FLYWAY_ENABLED=false`。
- `sys_audit_log` 当前为 `82` 行。该表会受到此前已披露的认证/登录审计影响，不能作为固定业务数据基线；本次脚本本身不执行登录或写入。

以上是本轮可重现的直接日志/查询证据，不代表重新执行了历史迁移。

## Forward / entity / rollback 时间线

| 日期 | 事件 | 证据类型 | 当前可复核性 |
|---|---|---|---|
| 2026-08-15 | 历史 Gate A-D：一次性 Flyway、备份、持久 V2 与原子回归记录在历史闭环文档中 | 报告摘要：`docs/audits/2026-08-15-persistent-environment-closure.md` 与 manifest | 可读；原始命令日志不在当前工作区 |
| 2026-08-26 | 通用产品/BOM V3/V4 已在用户明确批准后应用到持久 Compose；V4 权限回填和健康/Compose 验证记录在报告中 | 报告摘要：`docs/audits/2026-08-26-generic-product-bom-gap-closure-verification.md` | 可读；本轮不重放 migration |
| 2026-08-27 | 当前 history、实体列定义、行数、健康和启动配置只读复核 | 直接查询/命令：本附录脚本输出 | 当前可复核 |
| 2026-08-28 | 重跑同一只读脚本；随后完成获批的隔离 forward/rollback/restore 和持久 V4 no-op 启动 | 直接查询/命令：本附录脚本输出；演练 JSON 与 Compose 前后快照 | 当前安全路径可复核；`sys_audit_log` 作为可变审计表单独记录；原始历史控制台时间线仍为间接证据 |

“先 migration 后实体部署”的完整时间戳、停止/回滚镜像和恢复演练，当前只有历史报告摘要或间接推断，不能当作本轮直接证据。

## 不执行的复核清单

复核脚本覆盖：

1. `flyway_schema_history` 成功版本与安装顺序；
2. `sales_order_item` 两个时间列 nullable/data type；
3. `sales_order_item` 业务行数与空时间戳行数；
4. backend 镜像 digest、`FLYWAY_ENABLED`、Compose 状态；
5. Actuator 健康与 backend 启动配置读取。

脚本没有 `FLYWAY_ENABLED=true`、`INSERT`、`UPDATE`、`DELETE`、`ALTER`、`DROP`、`TRUNCATE` 或 `docker compose up --build`。

## Approved Rehearsal Evidence / 2026-08-28

`docs/audits/2026-08-28-flyway-release-rollback-rehearsal.json` records the separately approved run. The isolated full-forward path imported the manifest-matched pre-V2 backup, started the current backend image with Flyway enabled, and recorded successful V1 baseline plus V2/V3/V4 migrations. The migrated database retained 7 `sales_order_item` rows, had two `DATETIME NOT NULL` timestamp columns, and had zero null timestamp rows. A separate V2-target run passed the bounded rollback preconditions, preserved 7 rows, removed only the two V2 columns and successful V2 history row, and retained the V1 baseline. A fresh backup import reproduced the pre-V2 state with zero timestamp columns; all temporary containers were removed.

For the persistent Compose no-op check, `docs/audits/2026-08-28-compose-before-persistent-release.txt` and `docs/audits/2026-08-28-compose-after-persistent-release.txt` capture service state before and after stopping/restarting only `backend`. The Flyway-enabled current image started against the persistent V4 database without changing history or stable business counts (`sales_order=5`, `sales_order_item=7`, `inventory_item=5`, `product_bom=0`, `product_bom_item=0`); the normal backend then returned `healthy` and Actuator `UP` with `FLYWAY_ENABLED=false`, as recorded in `docs/audits/2026-08-28-persistent-release-final-health.json`. No persistent volume was removed or rebuilt, and no business DML was executed.

## 严格结论

Task 11 / P2-04 的当前 V1-V4 schema/history、备份元数据、应用健康和本轮安全演练已直接复核；原始历史控制台时间戳及精确实体镜像顺序仍不可从当前工作区重建，因此保留“当前演练已证实；历史追溯仍部分证据”的边界。任何新的持久 DDL、migration、回滚或部署演练仍须按项目门禁单独审批。
