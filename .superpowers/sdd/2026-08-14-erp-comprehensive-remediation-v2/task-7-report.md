# Task 7 Report: Dashboard real metrics

## Status

DONE - FIX ROUND 1 APPROVED

## Fix Round 1

The independent review findings are closed in this round.

- Important 1: removed module-lifetime `realDashboardStatic`. `dashboard(range)` now always performs the initial full dashboard load, while typed `dashboardTrend(range)` is used only by the mounted Dashboard range-change path. The SPA-navigation E2E proves a fresh full endpoint set after returning to Dashboard, then trend-only traffic for the 12m change.
- Important 2: a centralized `momPresentation` helper always formats one decimal; positive/negative values keep their existing visual direction and zero displays neutral `持平 0.0%` with the `flat` class.
- Minor 3: Mock reuses the exported `DashboardRange` type and rejects invalid runtime values such as `7m`.
- Minor 4: backend coverage now fixes the clock at `2024-06-30T16:30:00Z`, which is July 1 in Asia/Shanghai, verifies `3 -> 4 = 33.3`, excludes the end-exclusive August boundary, and prewarms/clears summary, product ratio, and every trend cache through the real transactional `InventoryService.stockIn` write.

### Fix Round 1 RED

Full output: `task-7-fix-round-1-red.log`.

- `npm test -- --run tests/dashboard.test.ts`: 4 tests, 2 expected failures. Mock accepted `7m`, and the UI rendered `50%` rather than `50.0%` (also exposing the incorrect zero-up state in the same assertion path).
- The revised real-adapter SPA navigation test then failed because the remounted Dashboard did not call all six static/trend endpoints while `realDashboardStatic` remained populated.
- `DashboardMetricsIntegrationTest` was green 4/4 before frontend production changes; those new tests lock behavior already correctly implemented on the backend rather than inventing a backend regression.

### Fix Round 1 GREEN

Full output: `task-7-fix-round-1-green.log`.

- `mvn '-Dtest=DashboardMetricsIntegrationTest,DashboardReportContractIntegrationTest' test`: 7 tests, 0 failures, 0 errors, 0 skipped. `DashboardMetricsIntegrationTest` 4/4; contract test 3/3.
- `npm test -- --run tests/dashboard.test.ts`: 4/4 passed.
- `npm test -- --run`: 9 files, 63/63 passed.
- `npx vue-tsc -b --pretty false`: passed with no diagnostics.
- `npm run build`: passed.
- `npx playwright test -c playwright.real.config.ts -g 'dashboard'`: 1/1 passed on isolated H2 test profile.

### Fix Round 1 Self-review

- No module-level dashboard data cache remains, so logout/login, business writes, and Dashboard remounts cannot retain the previous session's static dashboard response.
- The trend-only call can only replace `months` and `salesTrend`; it cannot overwrite the current summary, KPI cards, documents, alerts, or ratio data.
- Range validation is both compile-time typed and runtime enforced in Mock mode.
- The cache test calls a proxied, existing `@Transactional` service method and asserts cache state after its committed write; it does not invoke the invalidation aspect directly.
- The build retains the pre-existing Vite advisory for large `echarts`/`element` chunks; it is non-blocking and outside this fix scope.

## Changed files

- `erp-server/src/main/java/com/example/erp/config/DashboardTimeConfig.java`
- `erp-server/src/main/java/com/example/erp/dashboard/vo/DashboardRange.java`
- `erp-server/src/main/java/com/example/erp/dashboard/controller/DashboardController.java`
- `erp-server/src/main/java/com/example/erp/dashboard/service/DashboardService.java`
- `erp-server/src/main/java/com/example/erp/dashboard/service/impl/DashboardServiceImpl.java`
- `erp-server/src/main/java/com/example/erp/dashboard/DashboardCacheInvalidationAspect.java`
- `erp-server/src/test/java/com/example/erp/dashboard/DashboardMetricsIntegrationTest.java`
- `erp-server/src/test/java/com/example/erp/contract/DashboardReportContractIntegrationTest.java`
- `erp-web/src/api/adapter.ts`
- `erp-web/src/mock/service.ts`
- `erp-web/src/mock/seed.ts`
- `erp-web/src/views/dashboard/index.vue`
- `erp-web/tests/dashboard.test.ts`
- `erp-web/e2e/real-adapter.spec.ts`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-7-red-proof.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-7-green-proof.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-7-fix-round-1-red.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-7-fix-round-1-green.log`

`DashboardSummaryVO` was reviewed but not changed: its existing named nullable `BigDecimal` plus explicit availability flags already provide the required response boundary.

## RED evidence

Commands and full output are in `task-7-red-proof.log`.

1. `cd erp-server; mvn -Dtest=DashboardMetricsIntegrationTest test`
   - Expected failure observed: 3 tests failed.
   - Observed missing behavior: fixed `12.5` was returned instead of `50.0` and `0.0`; the trend contained 2 points rather than the required 6 continuous points.
2. `cd erp-web; npm test -- --run tests/dashboard.test.ts`
   - Expected failure observed: 1 of 2 tests failed.
   - Observed missing behavior: `apiAdapter.dashboard()` was invoked with no range instead of `dashboard('6m')`.

## GREEN evidence

Final backend/frontend command output is in `task-7-green-proof.log`.

1. `cd erp-server; mvn '-Dtest=DashboardMetricsIntegrationTest,DashboardReportContractIntegrationTest' test`
   - PASS: 6 tests, 0 failures, 0 errors, 0 skipped.
   - Includes `DashboardMetricsIntegrationTest`: 3 tests, 0 failures, 0 errors.
2. `cd erp-web; npm test -- --run tests/dashboard.test.ts`
   - PASS: 1 file, 3 tests.
3. `cd erp-web; npm run build`
   - PASS: `vue-tsc -b && vite build` completed successfully.
4. Previously executed in this task, after verifying its `test` profile uses isolated H2 and the selected case is login plus GET only:
   - `cd erp-web; npx playwright test -c playwright.real.config.ts -g 'dashboard'`
   - PASS: 1 test in 32.1 seconds.

The Vite build reports its existing large-chunk advisory for `echarts` and `element`; it does not fail the build and this task did not alter chunking.

## Requirement mapping

| Requirement | Evidence |
| --- | --- |
| Sales and purchase MoM use current/previous natural months | `DashboardServiceImpl` queries `order_date >= startInclusive AND order_date < endExclusive`; integration test asserts +50.0 and -50.0. |
| Production MoM uses creation time | Query uses `production_order.created_at`; test deliberately gives a June planned date and July `created_at`, asserting +100.0. |
| Fixed Asia/Shanghai time | Production `Clock` bean uses `ZoneId.of("Asia/Shanghai")`; integration test supplies a primary fixed clock at 2024-07-15. |
| Zero rules | Integration test asserts 0.0 for two empty months and 100.0 for previous-zero/current-positive. |
| Unavailable inventory/AR/AP | Summary returns `null` and `false`; component test asserts `暂无环比`. |
| Strict 6m/9m/12m, continuity, zero fill | `DashboardRange`, controller binding, and service month sequence; integration test verifies exact 6/9/12 counts and HTTP 400 for 7m. |
| Cache key/invalidation | Trend cache key is the enum wire value; existing transactional invalidation clears the full trend cache, including all range keys. |
| Fixed frontend adapter signature | `export type DashboardRange = '6m' | '9m' | '12m'`; `dashboard(range: DashboardRange): Promise<DashboardData>`. |
| Default 6m and trend-only range change | Component starts at 6m and performs a complete load on every mount; the range-change path calls typed `dashboardTrend(range)` and merges only trend data. Real-adapter E2E proves remount refresh plus trend-only 12m traffic. |
| Summary sales amount in donut center | Component derives the center from the summary sales KPI and formats it with `formatMoney`; test rejects the old literal. |
| Mock range behavior | Mock dashboard test asserts exact 6/9/12 trend lengths. |

## Self-review

- The controller remains typed as `DashboardRange`; invalid values are mapped locally to HTTP 400 instead of accepting an arbitrary string or returning a generic 500.
- Range aggregation is parameterized and bounded by fixed month start/end values. No SQL embeds a test year.
- MoM division is rounded to one decimal with explicit zero-denominator handling.
- Existing all-time KPI totals remain separate from current-month comparison values.
- The frontend uses the existing request wrapper with typed response generics, not an Axios response-tuple cast.
- A source scan confirmed the former six hard-coded backend MoM values and the hard-coded donut-center amount are absent from the Dashboard implementation paths.

## Not run / remaining limits

- Full Maven was not run; the targeted backend suite was 7/7, full Vitest was 63/63, type-check/build passed, and the dashboard-only real-adapter E2E was 1/1.
- Mock and real dashboard E2E were not run concurrently. Compose E2E was intentionally not run.
- No browser screenshot comparison was added because the dashboard-only real-adapter E2E verifies the selected range request rather than visual pixel changes.

## Safety boundary

- No persistent MySQL or Redis connection/write was used.
- No migration, DDL, Docker rebuild, deployment, remote mutation, commit, or root-level Git command was run.
- Backend tests and the real-adapter E2E used the repository's isolated H2 `test` profile.
