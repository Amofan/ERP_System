# Task 8 Review

### Spec Compliance

- ✅ Spec compliant for the explicitly bound real-API contracts. The count and records paths reuse the same `groupedSql`, preserve the identical filter-parameter prefix, and append bound `LIMIT ? OFFSET ?` values (`erp-server/src/main/java/com/example/erp/reports/service/impl/SalesReportServiceImpl.java:118-150`). The precise route remains protected by the class-level `reports:sales:view` authority and calls `ExcelExportService.export("reports", query)` with the required XLSX filename/media type (`erp-server/src/main/java/com/example/erp/reports/controller/SalesReportController.java:30-68`). The unchanged compatibility controller also delegates `/api/export/reports` to the same service entry point (`erp-server/src/main/java/com/example/erp/export/ExcelExportController.java:3-4`).
- ✅ The frontend object contract is exact (`erp-web/src/api/adapter.ts:22-39`), the four KPI cards and two trend series are fixed rather than backend-driven (`erp-web/src/views/reports/sales.vue:100-118`), filter/page/page-size reload behavior is wired (`erp-web/src/views/reports/sales.vue:32-40`, `erp-web/src/views/reports/sales.vue:77-90`), and total zero uses the shared `EmptyState` while nonzero totals use Element Plus pagination (`erp-web/src/views/reports/sales.vue:148`).
- ✅ Mock category options are derived from current inventory categories (`erp-web/src/mock/service.ts:66-69`), whose seed values use `电子产品` and `机械设备` consistently (`erp-web/src/mock/seed.ts:23-30`); legacy customer and salesperson-name filters remain present (`erp-web/src/mock/service.ts:335-340`).
- ⚠️ No binding requirement remains unverifiable from the supplied diff plus the focused unchanged-code checks. The one-month browser fixture does not exercise page 2, but the page-11 H2 integration assertion and component pagination assertions cover that behavior at the service and view boundaries (`erp-server/src/test/java/com/example/erp/reports/SalesReportIntegrationTest.java:75-109`, `erp-web/tests/sales-report.test.ts:54-79`).

### Strengths

- The 105-month test checks the last partial page and workbook row count, so the former 100-row backend export cap has direct behavior evidence (`erp-server/src/test/java/com/example/erp/reports/SalesReportIntegrationTest.java:75-109`).
- The export loop makes progress by advancing the page and fails when a nonzero advertised total is followed by an empty page, avoiding the former endless empty-page loop (`erp-server/src/main/java/com/example/erp/export/ExcelExportService.java:72-88`).
- SQL filters remain parameter-bound; only fixed SQL fragments are formatted, and pagination values are appended after the filter parameters (`erp-server/src/main/java/com/example/erp/reports/service/impl/SalesReportServiceImpl.java:127-150`, `erp-server/src/main/java/com/example/erp/reports/service/impl/SalesReportServiceImpl.java:172-205`).
- The E2E additions verify the exact download route, exactly four KPI elements, and the shared empty state without performing persistent business writes (`erp-web/e2e/real-adapter.spec.ts:154-204`).

### Issues

#### Critical (Must Fix)

None.

#### Important (Should Fix)

1. `erp-web/src/views/reports/sales.vue:91-96`, `erp-web/src/mock/service.ts:347-375`, `erp-web/src/api/adapter.ts:8` - Mock-mode export now serializes only `data.details.records`, which is the current page slice. Because Mock mode is the default unless `VITE_USE_MOCK=false`, a report with more grouped months than `pageSize` silently exports only the visible page; exporting from page 2 also omits page 1. This is a user-visible regression introduced by adopting paged details and makes Mock behavior materially diverge from the complete real XLSX export. Fetch/materialize all filtered Mock detail pages before generating CSV, or implement a dedicated Mock export path, and add a regression test with more groups than one page.

#### Minor (Nice to Have)

1. `erp-server/src/test/java/com/example/erp/reports/SalesReportIntegrationTest.java:93-97` - The JDBC spy assertion accepts any argument array and only checks that some records SQL contains `LIMIT ? OFFSET ?`; it does not prove the requested filter-parameter ordering or that count and records use the same grouped SQL. The implementation is currently correct (`erp-server/src/main/java/com/example/erp/reports/service/impl/SalesReportServiceImpl.java:118-150`), but the structural regression proof is weak. Capture both SQL statements and argument arrays, then assert the shared grouped fragment and the filter-prefix/limit/offset ordering.
2. `erp-server/src/test/java/com/example/erp/reports/SalesReportIntegrationTest.java:11`, `erp-server/src/test/java/com/example/erp/reports/SalesReportIntegrationTest.java:43`, `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-8-green-proof.log:36-68` - The new test uses deprecated, removal-marked `@SpyBean` and produces repeated compiler/JVM warning noise. Replace it with the supported Spring test bean-override spy mechanism and keep verification output clean; the transcript also contains pre-existing Rollup/chunk and `NO_COLOR` warnings at lines 283-327 and 377-385 that should be separately tracked rather than normalized as pristine output.
3. `erp-web/src/mock/seed.ts:206-230` - `reportData` is now unused and still exposes the obsolete array-shaped report contract (`summary`, `months`, `sales`, `costs`, `categories`, raw `details`). Leaving a public stale fixture beside the new object contract invites future accidental reuse and duplicates report seed logic. Remove it or convert it to the current `SalesReportData` shape if a fixture is still needed.

### Focused Checks

- Read the unchanged compatibility export controller to verify `/api/export/reports` still reaches `ExcelExportService.export("reports", query)`; no broad source crawl was performed (`erp-server/src/main/java/com/example/erp/export/ExcelExportController.java:3-4`).
- Read `PageQuery` to confirm validated page/page-size types and all filter fields accepted by both routes (`erp-server/src/main/java/com/example/erp/common/PageQuery.java:9-34`).
- Checked `reportData` references with a focused search; the only project occurrence is its definition at `erp-web/src/mock/seed.ts:206`.
- No test suite was re-run; the supplied RED/GREEN transcripts and code evidence answered the concrete correctness questions.

### Assessment

**Task quality:** Needs fixes

**Task 8 approved:** No

**Open counts:** Critical 0, Important 1, Minor 3

**Reasoning:** The bound real backend and UI contracts are implemented cleanly and the reported layered tests are credible, but the newly paginated default Mock workflow now exports only the current page. That incomplete-export regression is user-visible and should be fixed before Task 8 is accepted.
