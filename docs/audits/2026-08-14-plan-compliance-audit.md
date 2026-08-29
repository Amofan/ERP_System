# ERP Plan Compliance Audit

**Audit refreshed:** 2026-08-15
**Baseline:** `ERP后台管理系统_完整代码生成提示词与架构.md`（42 章）
**Current plan:** `docs/superpowers/plans/2026-08-14-erp-comprehensive-remediation-v2.md`

## Audit Method

- `Complete` 仅表示当前源码和本轮或既有任务证据覆盖本章要求。
- `Reasonable deviation` 表示结构与建议样例不同，但行为契约等价。
- `Prepared; persistent pending` 表示 migration 机制和一次性验证已建立，但当前持久实例未获批准应用。
- `Partial / approval-gated` 不等于失败；表示 Compose、持久 MySQL 或部署证据仍被明确门禁。
- Task 15 的 fresh 命令证据见 `docs/audits/2026-08-14-remediation-verification.md`。

## Executive Conclusion

安全范围代码、H2 后端、前端 unit/type/build、Mock E2E、隔离 H2 real-adapter、30 视口视觉矩阵以及后续持久环境闭环均已完成验证。2026-08-15 的补充闭环完成了 disposable Flyway、持久 MySQL atomic/V2、源码当前态 Compose health 和 Compose E2E；`FULL_ENVIRONMENT_VERIFIED` 仅描述该 2026-08-15 执行窗口的历史快照，不代表 2026-08-28 当前状态。当前严格状态见 [2026-08-28 literal audit](2026-08-28-total-plan-literal-audit.md)。部署/远程操作和 Chapter 31 产品规则不属于该本地完成声明。

| Status | Chapters | Count |
|---|---|---:|
| Complete | 1-3, 5-30, 32-36, 38-42 | 39 |
| Reasonable deviation | 4, 37 | 2 |
| Recommended item pending product decision | 31 | 1 |

## Chapter-by-Chapter Traceability

| Ch. | Status | Current evidence | Current conclusion |
|---:|---|---|---|
| 1 | Complete | `erp-web/src`, `erp-server/src`, `sql`; Task 15 build/E2E logs | Runnable full-stack ERP and Mock mode both exist. |
| 2 | Complete | `erp-web/src/router/index.ts`, `AppSidebar.vue`; Mock `37/37`, real `12/12` | Ten planned routes render and navigate. |
| 3 | Complete | `erp-web/src/assets/styles/index.css`; Task 14 visual matrix | Shared shell, typography, spacing and responsive rules are covered. |
| 4 | Reasonable deviation | `erp-web/src/api/adapter.ts`, `types`, shared page components | Config-driven adapter/shared types replace the suggested per-domain directory split without changing behavior. |
| 5 | Complete | `AppHeader.vue`, `AppSidebar.vue`; `accessibility-and-busy.test.ts`; visual matrix structural tests | Search, account actions, accessible names, keyboard behavior and navigation are implemented. |
| 6 | Complete | Dashboard VO/service/view; `DashboardMetricsIntegrationTest`; Dashboard Vitest and real E2E | Real rolling `6m/9m/12m` ranges, backend MoM and unavailable states replace fixed values. |
| 7 | Complete | sales VO/service, dynamic lookup, `RecordDrawer.vue`; real sales workflow | CRUD/workflow, item pricing, validation, labels and state actions are coherent. |
| 8 | Complete | purchase controller/service/config; real purchase workflow | Approval, receive, duplicate rejection and export paths are covered. |
| 9 | Complete | inventory service/mapper/config; real inventory workflow | Atomic in/out, exact quantities, overdraw rejection and status projection are covered. |
| 10 | Complete | production service/config; real production workflow | Legal action sequence and completed-state controls are verified. |
| 11 | Complete | receivable service/view; real receivable workflow | Statistics, exact `0.01` payment and overpayment rejection are verified in H2; persistent MySQL atomic evidence remains a Task 15 gate, not a chapter implementation gap. |
| 12 | Complete | `reports/sales.vue`, `SalesReportController.java`; report unit and real E2E | Four visible KPI, sales/cost series, pagination, empty state and exact export route work. |
| 13 | Complete | customer controller/service/config; master-data real E2E | Lifecycle, referenced-delete protection and dynamic lookup are verified. |
| 14 | Complete | supplier controller/service/config; master-data real E2E | Lifecycle, referenced-delete protection and dynamic lookup are verified. |
| 15 | Complete | user VO/service/config; `/api/lookups/roles`; real user workflow | Single-role assignment includes `REPORT_VIEWER`, token invalidation and password reset. |
| 16 | Complete | domain `vo` packages; `ResponseExposureIntegrationTest` | Controller responses use named VO/page contracts; Entity/raw Map exposure scan is clean. |
| 17 | Complete | `common/Result.java`; contract tests | JSON response envelope is unified; binary export is the documented exception. |
| 18 | Complete | `PageQuery`, `PageResult`; report and business-page tests | Bounded pagination, page reset, page 2 and empty state are covered. |
| 19 | Complete | V1/V2 migration files; disposable MySQL `3/3`; persistent history/column/null verification | Existing V1 schema was backed up, baselined and migrated to successful V2; both item timestamps are `DATETIME NOT NULL`. |
| 20 | Complete | `sql/permission.sql`, security annotations, sidebar guards | RBAC and `REPORT_VIEWER` permission projection are implemented. |
| 21 | Complete | auth/JWT services; auth integration and real user E2E | Login, expiry, refresh of effective authority and credential invalidation are covered. |
| 22 | Complete | `erp-web/src/utils/request.ts`, `api/adapter.ts`; request/export tests | JSON and Blob use shared timeout, 401 and error handling while preserving Axios context. |
| 23 | Complete | `BusinessTablePage.vue`, `RecordDrawer.vue`; Vitest | Shared loading/empty/error/disabled states and domain validation are covered. |
| 24 | Complete | state matrix, shared table actions; unit and real workflows | Visible actions follow legal backend/Mock states and request-level busy guards. |
| 25 | Complete | `mock/service.ts`, `mock/seed.ts`; Mock unit/E2E | Mock filtering, pagination, workflow, category semantics and full filtered export match the adapter contract. |
| 26 | Complete | `types/common.ts`, request wrapper; contract tests | Response and page samples match current typed contracts. |
| 27 | Complete | router and real/Mock route suites | Login, ten routes, metadata and permission guards are verified. |
| 28 | Complete | repository source plus Tasks 1-14 checkpoints | Aggregate generation requirements are implemented within documented deviations and gates. |
| 29 | Complete | ten view modules; 30-view visual matrix and structural assertions | Each planned page has current behavior and responsive evidence. |
| 30 | Complete | service interfaces/implementations and named Dashboard/report VO | Shared service contracts are typed; raw-map Dashboard/report boundaries were removed. |
| 31 | Pending product decision | Plan section `残余产品决策`; state-only order actions | Automatic sales/receivable, purchase/inventory and production/inventory links remain intentionally unimplemented until rules are approved. |
| 32 | Complete | inventory transaction table/entity/service; inventory tests | Stock movements and real operator IDs are recorded. |
| 33 | Complete | role/permission schema and seed; lookup/user tests | RBAC tables, roles and permission assignments are complete. |
| 34 | Complete | audit resolver/filter/tests | Semantic action, target ID, escaping-failure status and sensitive-value redaction are covered. |
| 35 | Complete | `ExcelExportService`, exact report export controller; export unit/real E2E | Real downloads XLSX; Mock downloads full filtered CSV with explicit `-mock` label. |
| 36 | Complete | `GlobalExceptionHandler`; validation and workflow tests | Validation, conflicts, authorization and fallback errors retain actionable messages. |
| 37 | Reasonable deviation | `docker-compose.yml`; `FLYWAY_ENABLED: "false"`; persistent closure audit | Four-service Compose and explicit Flyway-off default remain. A temporary override applied V2, then current-source images passed health and E2E with the default restored. |
| 38 | Complete | `README.md`; Task 15 documentation scan | Current lookup, KPI/export, migration gate, sequential E2E, visual and MySQL-test facts are documented. |
| 39 | Complete | Task 15 safe matrix plus persistent closure commands and manifest | Dedicated MySQL/Flyway, current Compose health, Redis and browser smoke pass; local environment acceptance is complete. |
| 40 | Complete | Task 15 placeholder/hard-code/secret scans; typed contract scans | No implementation placeholder, known Dashboard/lookup hard-code or real secret was found in the bounded source scan. |
| 41 | Complete | root structure and README | Required project form is present. |
| 42 | Complete | sequential Mock `37/37`, isolated-H2 real `12/12`, Compose smoke `1/1` | Frontend-to-real-API closure is verified for isolated H2 and the persistent local MySQL/Redis/Compose stack. Deployment remains outside local verification. |

## Timestamp Semantics

inventory_transaction and sys_audit_log are append-only records and intentionally contain created_at only. sales_order_item can be rebuilt when its parent sales order changes, so it contains both created_at and updated_at.

## P1/P2 Closure

All implementation P1/P2 items and local environment gates map to current code and passing evidence: typed Controller boundaries, dynamic lookup, Dashboard metrics, state/validation parity, exact report export/pagination/empty state, shared Blob handling, semantic audit records, seven real business families, 10-page visual regression, dedicated disposable/persistent MySQL tests, V2 and source-current Compose E2E. Only deployment/remote operations, backup restore testing and the Chapter 31 product decision remain outside this closure.

## Residual Risks

- Flyway 11.7.2 previously warned that MySQL 8.4 is newer than its latest tested MySQL 8.1; reassess before a persistent migration.
- Vite retains third-party PURE annotation and large chunk warnings; this plan did not introduce a packaging refactor.
- Mockito/Byte Buddy dynamic-agent and deprecated `@SpyBean` warnings remain test-tooling debt.
- Chapter 31 integrations require explicit product rules and a separate plan.

## Current-State Boundary Addendum / 2026-08-28

The chapter table above preserves its 2026-08-15 historical audit window and
its `FULL_ENVIRONMENT_VERIFIED` wording. That label is a 2026-08-15 historical
snapshot, not a current unconditional closure claim. The canonical current
strict boundary is [2026-08-28 literal audit](2026-08-28-total-plan-literal-audit.md);
the earlier matrix and code-line audit remain supporting dated evidence:

- VO minimum/additive-field and sensitive-field contracts are now covered by
  current regression tests; Dashboard UTC/Shanghai, percentage, zero-state and
  cache-key boundaries are current evidence.
- Persistent Flyway V1-V4 history, schema, row counts, backup metadata and
  normal `FLYWAY_ENABLED=false` runtime were read-only rechecked. The original
  forward/entity-release/rollback console chain and isolated backup restore
  remain unavailable for independent replay and still require a separate
  approval before any rehearsal.
- Compose structure acceptance now covers 12 routes x 3 viewports with 36
  screenshots. It is structural dynamic-data evidence, not a real-data pixel
  baseline; fixed-threshold pixels remain provided by the Mock visual matrix.
- The correct current overall wording is **业务主体已实现；严格总计划证据仍有部分缺口**.
