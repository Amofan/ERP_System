# Task 7 Fix Round 1 Dispatch

## Source Review

- Independent review: `E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\task-7-review.md`
- Base snapshot for this round: `E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\post-task-7`

## Required Fixes

### Important 1: remove the permanent frontend static snapshot

- Delete module-lifetime `realDashboardStatic` behavior from `erp-web/src/api/adapter.ts`.
- Keep the required public signature `dashboard(range: DashboardRange): Promise<DashboardData>` for a page's initial complete load.
- Add a strongly typed trend-only adapter method and use it only from the Dashboard range-change path.
- Initial mount and every remount must request the complete Dashboard payload; switching `6m/9m/12m` within the mounted page must request only `/dashboard/sales-trend` and merge only `months`/`salesTrend` into the current data.
- No dashboard data may survive logout/login, navigation away/back, or business writes through an unbounded module cache.
- Tests must prove full initial load, trend-only switching, and a fresh full request after unmount/remount. Extend the isolated real-adapter Dashboard E2E if needed to verify endpoint sets.

### Important 2: stable one-decimal and neutral zero MoM display

- Format every available change with exactly one decimal using a centralized helper.
- Positive values show the existing upward treatment; negative values show downward treatment; zero must show neutral `持平 0.0%` or equivalent and must not receive up/down arrow or class.
- Component tests must cover integer positive, integer negative, and zero values and assert visible text plus neutral zero styling.

### Minor 3: strict Mock range boundary

- Reuse/export the DashboardRange type rather than duplicating a divergent boundary where practical.
- At runtime allow only `6m`, `9m`, and `12m`; reject `7m` instead of slicing seven values.
- Add a regression test for the rejected illegal range.

### Minor 4: load-bearing backend tests

- Move the fixed instant to a UTC/Asia-Shanghai month-boundary split and verify the Dashboard uses the Shanghai natural month.
- Add a non-integral change example such as 3 -> 4 and assert `33.3`.
- Prewarm summary, product-ratio, and all three trend range caches; invoke an existing real `@Transactional` business service write against isolated H2; assert every dashboard cache is cleared and a subsequent query observes the write. Do not call the aspect directly as the primary assertion.

## Workflow And Evidence

1. Add the regression tests first and run them to a meaningful RED. Save output in `task-7-fix-round-1-red.log`.
2. Apply the smallest coherent implementation.
3. Run at least:
   - `mvn '-Dtest=DashboardMetricsIntegrationTest,DashboardReportContractIntegrationTest' test`
   - `npm test -- --run tests/dashboard.test.ts`
   - `npm test -- --run`
   - `npx vue-tsc -b --pretty false`
   - `npm run build`
   - `npx playwright test -c playwright.real.config.ts -g 'dashboard'`
4. Save GREEN output in `task-7-fix-round-1-green.log`.
5. Update `task-7-report.md` with the fix round, exact counts, self-review, and any residual concern.

## Safety

- All backend and real-adapter tests must use the isolated H2 `test` profile.
- No persistent MySQL/Redis, migration, DDL, Docker rebuild, deployment, remote mutation, commit, or destructive Git operation.
- Root is not a Git repository; do not fabricate Git evidence.
