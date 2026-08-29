# ERP Remediation Final Verification

**Safe-scope verification date:** 2026-08-15
**Environment:** Windows, Java 17, Maven 3.9, Node 22, Chrome Playwright; no approved persistent MySQL/Redis/Compose operation.

| Command/Check | Date | Exit | Count | Result | Known skips/risks |
|---|---|---:|---:|---|---|
| `mvn -Dtest=ErpApiIntegrationTest test` before test repair | 2026-08-15 | 1 | 30 tests; 2 failed | Expected RED reproduced the fixed `2024-06` month and removed `2m` contract | Test-only failure; no production change |
| `mvn -Dtest=ErpApiIntegrationTest test` after repair | 2026-08-15 | 0 | 30/30 | Rolling Shanghai month and `6m/9m/12m` contract pass | Mockito/agent warning remains |
| Initial `mvn test` | 2026-08-15 | 1 | 116 tests; 3 errors; 3 skips | Exposed missing opt-in gate on `FlywayMigrationMySqlTest` | Testcontainers probed for Docker, found no engine, started no container and touched no MySQL |
| Final `mvn test` | 2026-08-15 | 0 | 116; 0 failures; 0 errors; 6 skips | Ordinary H2 suite passes | 3 atomic MySQL and 3 Flyway disposable-container tests are explicitly skipped |
| `npm test` | 2026-08-15 | 0 | 12 files; 87/87 | Frontend unit suite passes | None |
| `npx vue-tsc --noEmit -p tsconfig.app.json` | 2026-08-15 | 0 | 0 diagnostics | Type check passes | None |
| `npm run build` | 2026-08-15 | 0 | 2317 modules | Production build passes | Third-party PURE annotation warnings; ECharts and Element Plus chunks exceed 500 kB |
| `npm run test:e2e` | 2026-08-15 | 0 | 37/37 | Mock suite passes with one worker | Node `NO_COLOR`/`FORCE_COLOR` warning |
| 10 pages x 3 viewport visual matrix within Mock suite | 2026-08-15 | 0 | 30/30 viewports + 3 structural | `1600x900`, `1920x1080`, `390x844` pass fixed threshold `0.20` / ratio `0.08` | Responsive goldens are regression evidence, not a separate mobile design source |
| Initial `npm run test:e2e:real` | 2026-08-15 | 1 | 3 passed; 1 failed; 8 not run | Found stale KPI text assertion requiring `.00` after accepted no-decimal visual formatting | Production report data was correct |
| Targeted real report E2E after repair | 2026-08-15 | 0 | 1/1 | Filter, table and XLSX download path pass | None |
| Final `npm run test:e2e:real` | 2026-08-15 | 0 | 12/12 | Isolated H2 real-adapter suite passes with one worker | No persistent MySQL/Redis used |
| Task 11 historical `mvn -Dtest=FlywayMigrationMySqlTest test` | 2026-08-15 historical evidence | 0 | 3/3 | Empty V1/V2, baseline/backfill and fresh Compose SQL order passed in disposable MySQL 8.4 | Not rerun in Task 15; Flyway 11.7.2/MySQL 8.4 support warning remains |
| Bounded placeholder/hard-code/secret scan | 2026-08-15 | 0 | 0 placeholders; 0 known hard-codes; 27 candidates reviewed | No real secret found; candidates were environment references, explicit local/example values, test values or password-field handling | Paths and line numbers only in `task-15-scan-final.log`; summary in `task-15-scan-final-summary.log` |
| No-Git final file manifest | 2026-08-15 | 0 | baseline 164; final 282; delta +118 | Final bounded source/config/document inventory generated | The manifest excludes itself, generated dependencies and test/build outputs |
| Task checkpoint completeness | 2026-08-15 | 0 | Task 0 through Task 15 | One append-only section exists for every task | Task 15 records gated steps as unverified |
| Persistent database approval state | 2026-08-15 | N/A | 0 writes | `FLYWAY_ENABLED=false`; persistent V2 application is not claimed | No schema/history query was made because persistent MySQL access was prohibited |

## Real-Adapter Coverage

The final 12-test isolated-H2 suite covers the existing route/Dashboard/sales/report flows plus seven business families required by the remediation: customer, supplier, purchase, inventory, production, receivable and user. It also verifies dynamic lookup refresh, `REPORT_VIEWER`, exact report export, legal state actions, expected error paths, cleanup and browser/API issue monitoring.

## Approval-Gated Items

- `AtomicUpdateMySqlRegressionTest` against `127.0.0.1:3306`: not run.
- Fresh `FlywayMigrationMySqlTest` with Docker/Testcontainers: not run.
- `npm run test:e2e:compose`: not run.
- `docker compose ps`, backend Compose health and Redis `PING`: not run.
- Persistent migration V2/history/column/row verification, Task 11 Steps 7-10, image rebuild, deployment and remote operations: not run.

These items remain open in the plan. Safe-scope success must not be read as full persistent-environment acceptance.

## Snapshot Evidence

- `pre-task-15/snapshot-manifest.txt`: 281 entries, SHA-256 `98FAA43FC49F9045E63B29290C63DFA4E14F8EC01C258E92D36E2BA958253D58`.
- `post-task-15-safe/snapshot-manifest.txt`: 283 entries; final hash is recorded in `task-15-report.md` after the final documentation sync.
- `git diff --no-index --binary`: expected exit `1` because Task 15 changed files; retained as `task-15-no-index.diff`.
- `git diff --no-index --check` with Windows CR-at-EOL handling: expected exit `1` for a non-empty diff, zero whitespace diagnostics.

## Persistent Environment Addendum / 2026-08-15

The previously approval-gated local-environment checks were subsequently approved and executed under `docs/superpowers/plans/2026-08-15-erp-persistent-environment-closure.md`:

| Command/check | Exit/result |
|---|---|
| `mvn -Dtest=FlywayMigrationMySqlTest test` | exit 0; 3/3 disposable MySQL tests passed |
| `mvn -Dtest=AtomicUpdateMySqlRegressionTest test` | exit 0; 3/3 passed; before/after business values identical after rollback |
| Persistent backup and V2 | 32366-byte external backup; successful baseline V1 and SQL V2; two `DATETIME NOT NULL` columns; null count 0 |
| Source-current Compose | four services built/started; MySQL/Redis/backend healthy; backend HTTP 200; Redis PONG |
| Redis cache regression | summary RED, immutable-list RED, typed-cache GREEN 2/2 |
| Final `npm run test:e2e:compose` | exit 0; 1/1 passed across ten routes and three viewports |
| Final `mvn test` | exit 0; 118 tests; 0 failures/errors; 6 dedicated-gate skips |

The final local status was `FULL_ENVIRONMENT_VERIFIED` for the 2026-08-15 historical execution window only; it is not a claim about the current 2026-08-28 state. The current strict boundary is [2026-08-28 literal audit](2026-08-28-total-plan-literal-audit.md). Gate F deployment/remote operations and backup restore testing were not executed. Full evidence is in `docs/audits/2026-08-15-persistent-environment-closure.md` and its manifest.

## Current Status Addendum / 2026-08-27

The tables and conclusions above describe their historical execution windows; they do not represent the current persistent Compose state on 2026-08-28. The canonical current status is [2026-08-28 literal audit](2026-08-28-total-plan-literal-audit.md), supported by `docs/audits/2026-08-27-erp-total-plan-code-line-audit.md` and actual read-only checks performed on 2026-08-27: the persistent Compose `flyway_schema_history` contains successful V1, V2, V3 and V4 rows, while normal application and Compose backend startup retain `FLYWAY_ENABLED=false`.

`npm run test:e2e:compose` is not a zero-write check. It logs in to the persistent system, updates the administrator `last_login_at` and `updated_at` timestamps, and writes an `auth.login` audit record.

`AtomicUpdateMySqlRegressionTest` was separately approved and run in the 2026-08-27 execution window: 3/3 passed with transactional rollback assertions, and all `MYSQL_TEST_*` variables were cleared without recording their values. The 3/3 atomic result in the historical table above still belongs to the 2026-08-15 window; the current result is recorded in the 2026-08-27 audit.

## Current Testcontainers Addendum / 2026-08-27

The 2026-08-15 historical tables above remain unchanged. Current 2026-08-27 evidence is:

- `docker context ls` showed active `desktop-linux`; `docker version --format '{{.Client.Version}}|{{.Server.Version}}'` returned `29.6.2|29.6.2`; `docker info --format '{{.ServerVersion}}|{{.OSType}}'` returned `29.6.2|linux`.
- `mvn "-Dtest=FlywayMigrationMySqlTest" test` passed with 5 tests, 0 failures and 0 errors.
- The disposable container was `mysql:8.4`, and Flyway retained the warning that support/test coverage is through MySQL 8.1.
- This addendum does not replace the historical 2026-08-15 Docker-unavailable or Task 11 historical rows; it only records the later 2026-08-27 recovery and disposable Testcontainers result.

## Full-Plan Gap-Closure Addendum / 2026-08-27

本历史验证报告保留原执行窗口及原始计数。新计划本轮补充的当前证据如下：

- `mvn test`：146 tests，0 failures，0 errors，8 skipped；`ResponseExposureIntegrationTest` 8/8、`DashboardMetricsIntegrationTest` 6/6。
- `npm test`：19 files，132 tests passed；`vue-tsc --noEmit -p tsconfig.app.json` exit 0；`npm run build` exit 0（保留既有 PURE/大 chunk 警告）。
- Mock `visual-matrix.spec.ts`：33 passed；隔离 H2 `npm run test:e2e:real`：14 passed。
- Compose 结构 smoke：12 route tests，覆盖 12 路由 x 3 视口、36 张结构截图，exit 0；登录会更新管理员时间戳并写 `auth.login`，因此不是零写入检查。
- 持久 Flyway 只读复核见 `docs/audits/2026-08-27-persistent-flyway-recheck.ps1` 与 `docs/audits/2026-08-27-erp-total-plan-fact-matrix.md`。原始持久 forward/entity-release/rollback 控制台链、隔离备份恢复和真实数据像素基线仍未独立复现。

因此当前严格结论仍为：**业务主体已实现；严格总计划证据仍有部分缺口**。

## Safe Verification Refresh / 2026-08-28

本轮重新执行了不涉及持久 MySQL 写入的验证：backend `mvn test` 为 146 tests、0 failures、0 errors、8 skipped；frontend `npm test` 为 19 files、132 tests passed；`vue-tsc --noEmit -p tsconfig.app.json` exit 0；`npm run build` exit 0，2341 modules transformed；Mock visual 33/33；隔离 H2 real E2E 14/14。最新一次完整 Compose 结构 smoke 为 11 passed、1 failed（首个 Dashboard 登录在请求仍处于 loading 时未完成跳转）；随后仅 Dashboard 的 `--repeat-each=3` 为 3/3。故完整 Compose 套件尚不能作为稳定当前验收，当前严格结论以 [2026-08-28 literal audit](2026-08-28-total-plan-literal-audit.md) 为准。Compose 前后服务均保持 healthy。持久 MySQL 原子回归本轮未重跑，仍受单独审批门禁约束；其 2026-08-27 的 3/3 结果保留为已批准的历史证据。

## Compose Stability Follow-up / 2026-08-28

The earlier 11/1 result above remains an accurate pre-fix snapshot. The
failure was traced to the Playwright helper asserting navigation at its
five-second default before a valid login response could return inside the
Axios 15-second request bound. A controlled six-second response-delay
regression failed before the helper change and passed after it. The updated
full Compose suite then passed 13/13: the login-delay regression plus 12
route structure checks across three viewports. Details and scope are in
`docs/audits/2026-08-28-compose-login-stability.md`.
