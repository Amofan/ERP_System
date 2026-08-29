# ERP 总计划逐项对照审计

**审计日期：** 2026-08-27
**对照计划：** `docs/superpowers/plans/2026-08-14-erp-comprehensive-remediation-v2.md`
**审计范围：** 16 个 Task、P1-01 至 P2-07、Task 14 的 Mock 10 页 x 3 视口像素验收与 Compose 12 路由 x 3 视口结构验收，以及 Task 15 的测试、运行和文档门禁。

## 审计方法

- 逐项读取总计划的任务、文件、接口、行为和命令要求；计划中的历史 red 阶段只在有保留日志时记录为历史证据，不从现有绿测倒推。
- 对总计划列出的非通配路径做存在性核对，Task 0 至 Task 15 均没有缺失的明确路径。
- 读取当前控制器、VO、Lookup、Dashboard、报表、审计、Flyway、Mock/real adapter 和视觉矩阵测试；本报告不把“文件存在”单独作为行为完成证明。
- 先记录 2026-08-27 早先的 Docker daemon 不可用历史快照，再补充同日后续获批执行的 Testcontainers、Compose 只读/冒烟和持久 MySQL 原子回归结果。原子回归的事务写入会回滚，未执行 migration、DDL 或卷操作。
- `docs/audits/2026-08-27-erp-total-plan-fact-matrix.md` 是本轮严格事实矩阵：它把已实现、已测试、历史、部分完成和无法复核的发布证据分开记录，不改写历史计划复选框。

## 历史快照 / 2026-08-27 早前时点

| 命令 | 结果 | 边界 |
|---|---|---|
| `erp-server: mvn test` | 143 tests，0 failures，0 errors，8 skipped | H2/application 路径通过；5 个 Testcontainers 和 3 个持久 MySQL 原子测试按门禁跳过 |
| `erp-web: npm test` | 19 files，132 tests passed | Mock、组件、页面、可访问性和导出回归通过 |
| `erp-web: npx vue-tsc --noEmit -p tsconfig.app.json` | exit 0 | 无诊断 |
| `erp-web: npm run build` | exit 0 | 仅既有 Rollup PURE 注释及大 chunk 警告 |
| `erp-web: npm run test:e2e -- e2e/visual-matrix.spec.ts` | 33 passed | 30 个固定视口截图和 3 个结构/键盘断言通过 |
| `erp-web: npm run test:e2e:real` | 14 passed | 隔离 H2 real-adapter 串行 E2E 通过 |

历史阻塞快照（2026-08-27 早先时段）：执行 `docker version` 时，活动 `desktop-linux` context 指向的 `npipe:////./pipe/dockerDesktopLinuxEngine` 不存在；该状态随后通过启动 Docker Desktop 恢复。`$HOME/.testcontainers.properties` 仅强制 Npipe client strategy，不需要修改。当前专项结果以本报告 2026-08-27 后续复验附录为准。

## 当前证据 / 2026-08-27 后续获批结果

| 命令 | 结果 | 边界 |
|---|---|---|
| `docker context ls` / `docker version --format '{{.Client.Version}}|{{.Server.Version}}'` / `docker info --format '{{.ServerVersion}}|{{.OSType}}'` | `desktop-linux`；`29.6.2|29.6.2`；`29.6.2|linux` | Docker Desktop recovery 后 daemon 可用 |
| `erp-server: mvn "-Dtest=FlywayMigrationMySqlTest" test` | 5 tests，0 failures，0 errors | Disposable Testcontainers MySQL 8.4 通过；Flyway 仍提示 tested through MySQL 8.1 |
| `docker compose ps` / `GET /actuator/health` / Redis PONG / `flyway_schema_history` | four services up；`UP`；`PONG`；V1-V4 successful | 只读 Compose 结果，未改数据 |
| `erp-web: npm run test:e2e:compose` | 1 passed | 登录会更新时间戳并写 `auth.login` 审计，非零写入冒烟 |

## 最终门禁复验 / 2026-08-27

以下命令在文档收口前重新串行执行，结果作为本轮最终门禁证据；警告均为既有工具或依赖提示，不影响退出码：

| 命令 | 结果 |
|---|---|
| `erp-server: mvn test` | exit 0；143 tests，0 failures，0 errors，8 skipped（Flyway/Testcontainers 与持久原子门禁按条件跳过） |
| `erp-web: npm test` | exit 0；19 files，132 tests passed |
| `erp-web: npx vue-tsc --noEmit -p tsconfig.app.json` | exit 0；无诊断 |
| `erp-web: npm run build` | exit 0；2341 modules transformed；仅既有 PURE 注释和大 chunk 警告 |
| `erp-web: npm run test:e2e -- e2e/visual-matrix.spec.ts` | exit 0；33 passed（30 个固定视口 + 3 个结构/键盘断言） |
| `erp-web: npm run test:e2e:real` | exit 0；14 passed，0 failed，0 skipped；单 worker |

## 总计划任务矩阵

| Task | 计划要求与当前代码对照 | 本轮状态 | 结论 |
|---|---|---|---|
| 0 | 基线、文件清单、检查点和固定视觉/状态口径均存在于 `docs/audits/2026-08-14-*`。 | 历史基线可读；2026-08-27 后续 Compose 快照显示服务健康。 | 文档需收口，不需要重做业务实现。 |
| 1 | `LookupOptionVO`、`DictionaryOptionVO`、`PageVOMapper`、前端 common/domain 类型及 `ResponseExposureIntegrationTest` 均存在。 | 后端全量测试通过。 | 已实现并有本轮安全验证。 |
| 2 | Dashboard/销售报表具名 VO、类型化 Controller/Service 和契约测试均存在。 | `DashboardReportContractIntegrationTest` 包含在 143 项通过结果中。 | 已实现并有本轮安全验证。 |
| 3 | 销售、采购、库存、生产、应收、客户、供应商、用户均返回 VO；响应暴露测试覆盖敏感字段与标签。 | 后端全量测试通过。 | 已实现并有本轮安全验证。 |
| 4 | 九个 `/api/lookups` 路由和端点权限存在；Lookup 集成测试存在。 | 后端全量测试通过。 | 已实现并有本轮安全验证。 |
| 5 | 抽屉每次加载 lookup、查看模式不显示裸 ID、报表筛选与 Mock lookup 均有实现和组件测试。 | 前端 132 项通过。 | 已实现并有本轮安全验证。 |
| 6 | 状态矩阵、表单边界、收款精度、Mock 原子拒绝和生产筛选均有实现及测试。 | 前端 132 项和 real E2E 通过。 | 已实现并有本轮安全验证。 |
| 7 | Dashboard 使用上海时区 `Clock`、连续月份、严格 range 和可用性标记。 | Dashboard 集成、组件与 real E2E 通过。 | 已实现并有本轮安全验证。 |
| 8 | 销售报表具名契约、分页、空态、分类过滤和精确 XLSX 导出路由存在。 | 后端、前端和 real E2E 通过。 | 已实现并有本轮安全验证。 |
| 9 | 共用 Blob 错误处理、busy 防重、Mock 全量过滤导出存在。 | `export.test.ts` 包含在 132 项通过结果中。 | 已实现并有本轮安全验证。 |
| 10 | 主数据 ActiveStatus allow-list、审计 action/target/失败隔离和脱敏测试存在。 | 后端全量测试通过。 | 已实现并有本轮安全验证。 |
| 11 | V1-V4 migration、`SalesOrderItem` 时间戳、普通 Flyway 关闭和持久库历史 V4 均可见。 | 普通 H2 测试通过；一次性 MySQL Testcontainers 5/0/0 通过，持久库历史只读确认成功版本 1、2、3、4；持久原子回归 3/0/0 通过并回滚。 | 代码与一次性/持久 MySQL 门禁均已复验；Flyway 8.4 兼容性警告仍保留。 |
| 12 | Header 中文 accessible name、路由搜索、busy 防重、应收 Skeleton/Error 和 EmptyState 均有代码及 `accessibility-and-busy.test.ts`。 | 前端 132 项和视觉矩阵键盘断言通过。 | 已实现并有本轮安全验证。 |
| 13 | `real-adapter.spec.ts` 和 `fixtures/real-api.ts` 覆盖采购、库存、生产、应收、客户/供应商、用户、动态 lookup。 | 14 条隔离 H2 real E2E 通过。 | 已实现并有本轮安全验证。 |
| 14 | `visual-baseline-manifest.json`、10 份源裁剪、30 份参考图、提取脚本和 33 条视觉矩阵存在。 | 33 条 Mock 视觉/结构检查通过；Compose smoke 已覆盖 12 路由 x 3 视口、无溢出和图表绘制。 | Mock 基线验收完成；Compose smoke 不是参考图像素比对，因此持久 Compose 的 Task 14 基线矩阵仍未复验。 |
| 15 | README、检查点、最终清单和验证报告存在；普通测试、前端、类型、构建、Mock 视觉、real E2E 已重跑。 | 文档事实收口、Compose smoke、本轮最终安全矩阵和持久 MySQL 原子回归均已完成。 | 持久原子门禁已通过；Task 14 的持久 Compose 参考图像素矩阵仍未复验。 |

## P1/P2 结论

- P1-01 至 P1-08：当前源码、H2 集成、前端单测、Mock 视觉和 real E2E 均有本轮通过证据；P1-09 的 Mock 像素通过，Compose 12 路由 x 3 视口结构也通过，但 Compose 真实数据像素仍未复验。
- P2-01、P2-02、P2-03、P2-05、P2-06：当前源码和本轮测试有通过证据。
- P2-04：V1-V4 代码、当前 `flyway_schema_history` 只读结果（成功版本 1、2、3、4）、一次性 MySQL Testcontainers 5/0/0、持久 MySQL 原子回归 3/0/0，以及 2026-08-28 获批的隔离 forward/rollback/restore 与持久 V4 no-op 启动均有证据；原始历史控制台时间线和精确实体镜像顺序仍不可重建。
- P2-07：当前 README 与历史报告已披露 2026-08-27 事实，但最终状态仍依赖 Task 11/14 严格证据，因此暂记部分而非无条件收口。

## 审计结论

总计划的业务功能主体已经实现，且本轮安全范围内的后端、前端、类型、构建、10 页 x 3 视口、7 类 real API 流程及持久 MySQL 原子回归均通过。仍保留以下边界：

1. 持久 MySQL 原子回归本轮已获批准并通过；测试在事务内写入后回滚，环境变量已清理。2026-08-28 另完成了隔离 forward/rollback/restore 与持久 V4 no-op 发布核验，结果见下方附录。
2. `test:e2e:compose` 会登录持久系统，更新管理员 `last_login_at`、`updated_at` 并写入 `auth.login` 审计；该冒烟已完成，但它不是零写入检查。
3. Task 14 的持久 Compose 参考图像素矩阵未单独复验；Compose smoke 已验证路由、视口、无溢出和图表绘制，但不是参考图像素比对。

后续实施入口：`docs/superpowers/plans/2026-08-27-erp-total-plan-fact-closure.md`。

## Approved Flyway Release / Rollback Rehearsal / 2026-08-28

本轮在用户单独授权后执行 `docs/audits/2026-08-28-flyway-release-rollback-rehearsal.ps1`，正式证据为 `docs/audits/2026-08-28-flyway-release-rollback-rehearsal.json`。隔离 forward 从 pre-V2 备份导入后，当前 backend 镜像以 Flyway-enabled 模式成功启动并记录 V1 `BASELINE`、V2、V3、V4；`sales_order_item` 保持 7 行，两个时间列迁移后均为 `NOT NULL`，空值行数为 0。V2-target 隔离运行的 bounded rollback 保持 7 行、移除两列并仅删除成功 V2 history，V1 baseline 保留；再次导入备份恢复到零时间列的 pre-V2 状态。所有临时容器已清理。

持久 Compose 阶段记录了停止前/恢复后 `docker compose ps`：只启动一个不映射宿主端口的 Flyway-enabled 当前 backend 镜像，history 前后均为 V1-V4，五张稳定业务表行数前后均为 `5/7/5/0/0`，无 schema 或业务 DML 变化；随后恢复默认 backend，最终 Compose backend/MySQL 为 `healthy`，Actuator 为 `UP`，默认环境仍为 `FLYWAY_ENABLED=false`。该演练直接证明当前安全路径可复核，但不宣称重建原始历史控制台时间戳或精确的历史实体镜像发布顺序。

## Docker And Compose Follow-up Addendum / 2026-08-27

This same-day addendum records the later authorized environment checks. It does not rewrite the earlier Docker-daemon-unavailable snapshot above.

- After Docker Desktop recovery, `docker compose ps` reported the backend and MySQL healthy, with Redis and frontend up. `GET /actuator/health` returned `{"status":"UP"}`, Redis returned `PONG`, and the read-only persistent Compose `flyway_schema_history` query returned four successful rows: V1, V2, V3 and V4.
- `mvn "-Dtest=FlywayMigrationMySqlTest" test` passed: 5 tests, 0 failures and 0 errors. It used disposable Testcontainers MySQL 8.4 and retained Flyway's warning that MySQL 8.4 is above its tested 8.1 support level.
- `npm run test:e2e:compose` passed: 12 route tests, covering 36 route/viewports and 36 structural screenshots. It is not a zero-write check because login updates the administrator `last_login_at` and `updated_at` timestamps and writes an `auth.login` audit record; no migration, schema change, volume operation or business write was performed by this smoke test.
- `mvn "-Dtest=AtomicUpdateMySqlRegressionTest" test` passed: 3 tests, 0 failures and 0 errors. It ran against the persistent Compose MySQL after explicit approval; each test wrote inside a transaction, asserted the update behavior, rolled back, and the three `MYSQL_TEST_*` environment variables were cleared without printing their values.
- A post-test `docker compose ps` snapshot still showed backend and MySQL healthy, with Redis and frontend up; the atomic test did not change Compose service state.

## Strict Line-by-Line Reconciliation Addendum / 2026-08-27

The companion backend/DB line audit is recorded at `.superpowers/sdd/2026-08-27-full-plan-audit/backend-report.md`. After comparing the original plan wording with current files and evidence, the following stricter statuses apply; this addendum does not invalidate the passing business tests above.

| Scope | Strict status | Reason |
|---|---|---|
| Task 0 | Partial | Task 1 generated a same-day source manifest and read-only Compose/health/Redis snapshot; the complete file/service/`REPORT_VIEWER` baseline, state-matrix provenance, and bounded scan remain a 2026-08-14 historical snapshot. |
| Task 3 | Implemented and evidenced | Required VO fields, labels, sensitive-field protections, and explicitly additive Product/BOM compatibility fields pass the current contract regression. |
| Task 7 | Implemented and evidenced | `DashboardMetricsIntegrationTest` now covers UTC-to-Shanghai month boundaries, percentage/zero-denominator cases, and 6m/9m/12m cache-key invalidation; no persistent MySQL or Docker verification is implied. |
| Task 11 / P2-04 | Rehearsal evidenced; historical trace partial | V1-V4, disposable MySQL 5/5, current history/columns/counts, backup size/SHA-256, normal Flyway-off runtime, Atomic 3/3, and the approved isolated forward/rollback/restore plus persistent V4 no-op startup are evidenced. The original plan's console-log timestamps and exact historical entity-image ordering are not reconstructed. |
| Task 14 / P1-09 | Partial by strict real-data reading | Mock 30-view pixel regression passes. Compose structure smoke now covers 12 routes x 3 viewports with 36 screenshots, but does not perform a real-data pixel comparison for every viewport. |
| Task 15 / P2-07 | Partial | Current docs disclose the known boundaries, but the original historical unchecked steps are not equivalent to current `[x]` records, and final closure depends on the Task 11/14 evidence decisions. |

The remaining closure work is specified in `docs/superpowers/plans/2026-08-27-full-plan-audit-gap-closure.md`. Until that plan is executed or its deviations are explicitly accepted, the correct overall wording is **“业务主体已实现；严格总计划证据仍有部分缺口”**, not “总计划无条件全部完成”。

## Final Gap-Closure Verification / 2026-08-27

Fresh verification executed after Tasks 1-5:

| Command | Result |
|---|---|
| `erp-server: mvn test` | exit 0; 146 tests, 0 failures, 0 errors, 8 skipped |
| `erp-server: mvn "-Dtest=ResponseExposureIntegrationTest" test` | exit 0; 8/8 |
| `erp-server: mvn "-Dtest=DashboardMetricsIntegrationTest" test` | exit 0; 6/6 |
| `erp-server: mvn "-Dtest=FlywayMigrationMySqlTest" test` | exit 0; 5/5 disposable MySQL tests |
| `erp-web: npm test` | exit 0; 19 files, 132 tests passed |
| `erp-web: npx vue-tsc --noEmit -p tsconfig.app.json` | exit 0; no diagnostics |
| `erp-web: npm run build` | exit 0; 2341 modules transformed; existing warnings only |
| `erp-web: npm run test:e2e -- e2e/visual-matrix.spec.ts` | exit 0; 33 passed |
| `erp-web: npm run test:e2e:real` | exit 0; 14 passed |
| `erp-web: npm run test:e2e:compose` | exit 0; 12 passed; 36 route/viewports and 36 structure screenshots |
| `docs/audits/2026-08-27-persistent-flyway-recheck.ps1` | exit 0; read-only history/schema/count/health/runtime checks |
| `git diff --check` | exit 0; only existing LF/CRLF conversion warnings |

The Compose smoke login intentionally updates administrator login timestamps
and writes `auth.login`; it is not a zero-write check. Persistent forward/
entity-release/rollback console logs and isolated backup restoration remain
unverified and gated. The overall strict conclusion therefore remains
**业务主体已实现；严格总计划证据仍有部分缺口**.

## Task 1 Current-Facts Addendum / 2026-08-27

Task 1 of `docs/superpowers/plans/2026-08-27-full-plan-audit-gap-closure.md` generated `docs/audits/2026-08-27-erp-total-plan-current-file-manifest.txt` with 310 current source/document entries (excluding both mutable Task 1 outputs) and created `docs/audits/2026-08-27-erp-total-plan-fact-matrix.md`. The read-only environment snapshot reported backend and MySQL healthy, Redis and frontend up, backend health `UP`, and Redis `PONG`.

This is a current source/service baseline, not a rewrite of the 2026-08-14/15 historical execution windows. In particular, it does not re-run `REPORT_VIEWER` preconditions, business tests, migrations, DDL, backup/restore, image rebuild, deployment, or persistent MySQL writes. The fact matrix preserves Task 0, 3, 7, 11, 14, and 15 as partial where the strict original-plan evidence remains incomplete.

## Final Read-only Refresh / 2026-08-28

`docs/audits/2026-08-27-persistent-flyway-recheck.ps1` completed with exit 0 against the running Compose environment. A separate read-only metadata check also confirmed the external backup at `32,366` bytes with a matching SHA-256. The script confirmed V1-V4 success, `sales_order_item` timestamp columns as `DATETIME NOT NULL`, `0` null-timestamp rows, unchanged stable business counts, backend/MySQL health, Actuator `UP`, and `FLYWAY_ENABLED=false`. `sys_audit_log` was `82`, not the earlier `70`, which is expected because prior authorized Compose smoke writes `auth.login`; the recheck itself is unauthenticated and read-only.

The current manifest was regenerated with both mutable Task 1 outputs excluded and reconciled at `recorded=310`, `actual=310`. The bounded audit-document placeholder scan had `0` findings. One source secret-signature candidate was reviewed at the Authorization-header redaction test fixture and is not a real credential. A full safe verification refresh then ran on 2026-08-28: backend `mvn test` 146/0/0 with 8 skipped, frontend `npm test` 19 files/132 passed, `vue-tsc` exit 0, production build exit 0 with 2341 modules transformed, Mock visual 33 passed, isolated-H2 real E2E 14 passed, and authorized Compose structure smoke 12 passed covering 36 route/viewports. The Compose pre/post snapshots remained healthy. The persistent MySQL atomic regression was not rerun because it requires separate approval in the current turn. At the time of this read-only refresh, the original persistent forward/entity/rollback chain and isolated backup restoration were still unverified; the later approved rehearsal is recorded in the append-only section below, while the real-data pixel baseline remains outside the current boundary.

## Task 4 Persistent Flyway Read-only Evidence / 2026-08-27

- Direct current checks verified the repository-external historical backup exists and matches the manifest at 32,366 bytes and SHA-256 `match`; backup content was not read or restored.
- Direct current MySQL `SELECT` results show successful V1-V4 history, V1/V2 installed at 2026-08-15 22:52:54 and V3/V4 at 2026-08-26 19:34:57/20:08:09; `sales_order_item.created_at` and `updated_at` are both non-null `DATETIME` columns.
- The 2026-08-27 row-count snapshot recorded sales orders 5, sales-order items 7, inventory items 5, BOM headers 0, BOM items 0, and audit logs 70. This was a dated snapshot, not the current audit-log count; the audit-log table is mutable and later measured 82 on 2026-08-28, while business table counts remained stable. The four Compose services remained up, backend and MySQL were healthy, the health endpoint returned `UP`, and normal backend runtime retained `FLYWAY_ENABLED=false`.
- Historical reports provide the forward narrative: the 2026-08-15 report summarizes approved V1/V2 execution after backup, and the 2026-08-26 report summarizes approved V3 then V4 execution. Current source timestamps, Flyway history, schema, tables, and image/startup metadata corroborate the final state but do not recreate the original console/log order.
- `docs/audits/2026-08-27-persistent-flyway-recheck.ps1` is the non-executing recheck entry point. It contains only `SELECT`, Compose status, filtered image/startup inspection, and backend health reads. The remaining proof gap is a separately approved forward/rollback or isolated-restoration rehearsal; this task did not request or perform it.
