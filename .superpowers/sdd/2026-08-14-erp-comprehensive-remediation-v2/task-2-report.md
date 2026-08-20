# Task 2 Report: Typed Dashboard and Sales Report Responses

## Status

DONE_WITH_CONCERNS

## Files changed

- Created six Dashboard VO records under `erp-server/src/main/java/com/example/erp/dashboard/vo/`.
- Created five sales-report VO records under `erp-server/src/main/java/com/example/erp/reports/vo/`.
- Modified Dashboard and sales-report controllers, service interfaces, and service implementations to return the named VOs.
- Created `erp-server/src/test/java/com/example/erp/contract/DashboardReportContractIntegrationTest.java`.
- Created `erp-web/src/types/dashboard.ts` and `erp-web/src/types/reports.ts`.
- Modified `erp-server/src/main/java/com/example/erp/export/ExcelExportService.java` as a required typed-call-site update after `SalesReportService.details` changed from `PageResult<Map<...>>` to `PageResult<SalesReportDetailVO>`; workbook fields and export behavior are unchanged.

## Implementation notes

- Dashboard and report Controller/Service public signatures no longer contain raw `Map` response types.
- JDBC row mappers construct records directly. Amounts remain `BigDecimal`, counts use `long`, and dates remain `LocalDate`.
- Existing endpoint URLs, authorization annotations, `Result` wrappers, JSON field names, SQL filters, pagination behavior, and cache names remain unchanged.
- Dashboard's current hard-coded comparison values are preserved for Task 7, but each value now has the required availability boolean. No real comparison calculation was added in this task.
- Report export still converts typed report-detail records to the existing map-based workbook writer at the export boundary only.

## TDD evidence

Red command:

```powershell
Set-Location E:\erp-houtai-management-system\erp-server
mvn -Dtest=DashboardReportContractIntegrationTest test
```

Red result: exit 1; 3 tests ran, 2 failed. The reflection test listed raw `Map` return types on all Dashboard/report Controller and Service methods, and the Dashboard JSON test failed because `salesMoMAvailable` did not exist.

Green command:

```powershell
mvn -Dtest=DashboardReportContractIntegrationTest test
```

Green result: exit 0; `Tests run: 3, Failures: 0, Errors: 0, Skipped: 0`; `BUILD SUCCESS`.

## Regression verification

```powershell
mvn '-Dtest=DashboardReportContractIntegrationTest,ErpApiIntegrationTest' test
```

Result: exit 0; `Tests run: 33, Failures: 0, Errors: 0, Skipped: 0`; `BUILD SUCCESS`.

```powershell
npx vue-tsc -b --pretty false
```

Result: exit 0 with no diagnostics.

The targeted raw-Map scan over Dashboard/report controller and service packages returned no matches.

## Self-review

- Confirmed `DashboardSummaryVO` field order and names match the plan exactly.
- Confirmed visible report fields remain compatible with the existing adapter and prototype-first KPI decision.
- Confirmed no arbitrary metadata map was added to recent documents or inventory alerts.
- Confirmed the export compatibility update is limited to the changed typed response boundary.
- Confirmed no current persistent MySQL/Redis write, migration, image rebuild, or deployment occurred.

## Concerns

- Maven prints existing Mockito/JDK dynamic-agent warnings during Spring integration tests; the suites still exit 0. This task did not introduce or suppress those build-environment warnings.
- Full Maven, frontend unit/build, and browser suites were not run in Task 2; they remain later task/final-gate checks.
- The root is not a Git work tree, so review uses the no-index package at `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-2-review-package.md`.
