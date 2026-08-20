# SDD ledger — plan: docs/superpowers/plans/2026-08-14-erp-comprehensive-remediation-v2.md

Task 0: complete (no Git commit; baseline document, 164-entry file manifest, Compose health, backend UP, Redis PONG, placeholder scan clean)
Task 1: red verified (`mvn -Dtest=ResponseExposureIntegrationTest test` failed because `com.example.erp.common.vo` does not exist)
Task 1: fix round 1/5 (1 addressed, 0 open — test provenance and red-phase evidence reconciled; no Git commits)
Task 1: complete (no Git commits; spec/code review approved, fresh reversible red proof, Maven 3/3, vue-tsc exit 0)
Task 2: complete (no Git commits; typed Dashboard/report VO boundaries, Maven 33/33, vue-tsc exit 0, raw-Map scan clean)
Task 3: fix round 1/5 (4 addressed, 0 open - frontend nullability, nullable department, coherent active-role projection, and user list/export N+1; no Git commits)
Task 3: complete (no Git commits; scoped re-review clean, contract 7/7, Maven 43 passed and 3 MySQL-gated skipped, vue-tsc exit 0, Controller exposure scan clean)
Task 4: fix round 1/5 (4 addressed, 0 open - trimmed category report consumption, omitted update status preservation, transactional dynamic REPORT_VIEWER fixture, and user update rollback coverage; no Git commits)
Task 4: complete (no Git commits; scoped re-review clean, Lookup 9/9, Maven 52 passed and 3 MySQL-gated skipped, vue-tsc exit 0)
Task 5: fix round 1/5 (2 addressed, 1 open - sales price isolation and new coverage addressed; duplicate Mock salesperson labels remained; no Git commits)
Task 5: fix round 2/5 (1 addressed, 0 open - every active Mock salesperson now has a unique label and all-option ID/name parity coverage; no Git commits)
Task 5: complete (no Git commits; scoped re-review clean, full Vitest 19/19, vue-tsc exit 0, production build exit 0)
Task 6: fix round 1/5 (5 addressed, 0 open - status injection, stock-out adapter boundary, integer-cent receivables, empty sales items, and exact path coverage; no Git commits)
Task 6: complete (no Git commits; final scoped re-review approved, targeted 45/45, scoped 55/55, full Vitest 59/59, vue-tsc exit 0, production build exit 0, Mock Playwright 4/4)
Task 7: fix round 1/5 (4 addressed, 0 open - remount-safe full loading plus trend-only switching, exact neutral MoM presentation, strict Mock range, and time/rounding/cache coverage; no Git commits)
Task 7: complete (no Git commits; scoped re-review approved, backend 7/7, dashboard Vitest 4/4, full Vitest 63/63, vue-tsc exit 0, production build exit 0, isolated real Dashboard E2E 1/1)
Task 8: minor (deferred): strengthen the JDBC spy test to assert the shared grouped SQL and exact filter/LIMIT/OFFSET argument ordering
Task 8: minor (deferred): replace removal-marked `@SpyBean` and separately track Mockito/Rollup/NO_COLOR warning noise
Task 8: minor (deferred): remove or migrate the unused obsolete array-shaped `reportData` Mock fixture
Task 8: fix round 1/5 (1 addressed, 0 open - Mock export now materializes every filtered page without mutating the visible page; no Git commits)
Task 8: minor (deferred): include asynchronous Mock export fetching inside the shared exporting/error/finally lifecycle
Task 8: complete (no Git commits; scoped re-review approved, backend 2/2, targeted Vitest 21/21, full Vitest 66/66, vue-tsc exit 0, production build exit 0, isolated real report E2E 4/4)
Task 9: minor (deferred): make the real download E2E await filesystem stat, assert a positive file size, and verify the XLSX ZIP signature (`PK\x03\x04`)
Task 9: fix round 1/5 (1 Important and 1 related Minor addressed, 0 open load-bearing findings - single real-error notification, preserved original AxiosError identity/context, rejected-export busy recovery; no Git commits)
Task 9: complete (no Git commits; scoped re-review approved, controller fresh targeted Vitest 13/13, full Vitest 79/79, vue-tsc exit 0, production build exit 0, isolated-H2 download E2E 1/1)
Task 10: fix round 1/5 (3 Important and 1 Minor addressed, 0 open - omitted update status preservation, typed user role-change action override, effective audit status 500 for escaping failures, and complete audit regression matrix; no Git commits)
Task 10: complete (no Git commits; final scoped re-review approved, Task 10 tests 52/52, lookup regression 9/9, affected legacy audit assertion 1/1, full isolated-H2 Maven 111/113 passed with 3 MySQL-gated skips; two stale Dashboard assertions remain scheduled before Task 15)
Task 11 preparation: concern (deferred to pre-Step-8 gate): Boot-managed Flyway 11.7.2 passes exact MySQL 8.4 disposable-container verification but warns that its latest tested MySQL version is 8.1
Task 11 preparation: initial review requested changes (0 Critical, 1 Important, 0 Minor - fresh Compose-volume data seed omitted the new NOT NULL order-item timestamps)
Task 11 preparation: fix round 1/5 (1 Important addressed, 0 open - seed rows now inherit parent order timestamps and exact schema/permission/data initialization is covered in a third disposable MySQL container; no Git commits)
Task 11 preparation: complete (Steps 1-6 only; independent re-review approved, disposable MySQL 3/3, ordinary H2 regression 9/9, default-off checks clean, zero running containers, no persistent MySQL/Redis or Compose service used; Steps 7-10, P2-04, entity change, deployment, and source-current Compose remain pending separate approval)
Task 12: minor (deferred): complete the explicit Tab/Enter/Space acceptance matrix for every Header icon-only control, including search, full-screen, applications, and logout activation
Task 12: minor (deferred): add rejected-request retry and simultaneous distinct-row action regression assertions for the request-level busy map
Task 12: complete (no Git commits; independent review approved with Critical 0, Important 0, Minor 2 deferred; controller targeted Vitest 7/7, Mock Playwright 3/3, full Vitest 86/86, vue-tsc exit 0, production build exit 0; no Compose or persistent database used)
Task 13: investigation note (deferred observation): one controller run observed inventory available quantity increase by 6; the original run lacked request-count evidence, later isolated runs excluded input amplification, per-request backend amplification, and reused H2 state
Task 13: fix round 1/5 (3 Important and 1 Minor addressed, 0 open - response-backed console de-duplication, complete report-viewer menu proof, reset-context monitoring, and raw final-source GREEN evidence; no Git commits)
Task 13: complete (no Git commits; independent scoped re-review approved with Critical 0, Important 0, Minor 0; final isolated-H2 real-adapter 12/12, targeted purchase 1/1, targeted user 1/1, vue-tsc exit 0, data-test.sql unchanged, no Compose or persistent database used)
Task 14: initial review rejected checkpoint (navigation/sidebar/KPI/report-series/supplier semantic defects plus incomplete structural and image evidence)
Task 14: fix round 1/5 (navigation, visible receivable KPI, real report series, supplier clarity/tools, structural assertions, and fresh image evidence addressed; scoped re-review Critical 0, Important 1, Minor 2)
Task 14: fix round 2/5 (remaining Important resolved: report KPI/trend/category now always use adapter data; category legend derives percentage from amounts; 2 Minor visual-proof limits accepted for this stage)
Task 14: complete for Steps 1-9 (no Git commits; final Mock visual matrix 33/33, full Vitest 87/87, vue-tsc exit 0, production build exit 0, source 10/reference 30/actual 30/diff 0, post-task-14-fix-round-2 snapshot; Compose Step 10 and all persistent operations not executed)
Task 15: safe scope complete with approval gates open (no Git commits; Maven 116 with 0 failures/errors and 6 gated skips, Vitest 87/87, type/build exit 0, Mock E2E 37/37, isolated-H2 real E2E 12/12; persistent atomic MySQL, fresh Flyway Testcontainers, Compose E2E/health and persistent migration not executed)
Task 15: final review requested changes (Critical 0, Important 2, Minor 2 - README MySQL condition and evidence-path/scan reporting required fixes)
Task 15: fix round 1/5 (2 Important addressed - conditional Maven/MySQL documentation, fresh typecheck log, 25/25 evidence paths, and explicit 0/0/27/0 scan evidence; 2 Minor accepted for current stage)
