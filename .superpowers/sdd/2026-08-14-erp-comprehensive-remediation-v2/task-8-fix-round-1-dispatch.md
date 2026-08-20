# Task 8 Fix Round 1

## Open Important Finding

From `task-8-review.md`:

> `erp-web/src/views/reports/sales.vue:91-96`, `erp-web/src/mock/service.ts:347-375`, `erp-web/src/api/adapter.ts:8` - Mock-mode export now serializes only `data.details.records`, which is the current page slice. Because Mock mode is the default unless `VITE_USE_MOCK=false`, a report with more grouped months than `pageSize` silently exports only the visible page; exporting from page 2 also omits page 1. This is a user-visible regression introduced by adopting paged details and makes Mock behavior materially diverge from the complete real XLSX export. Fetch/materialize all filtered Mock detail pages before generating CSV, or implement a dedicated Mock export path, and add a regression test with more groups than one page.

## Required Fix

- Add a failing regression test that proves Mock export includes every filtered grouped detail row when results exceed one page, including when the currently displayed page is page 2.
- Implement the smallest coherent fix so Mock export is full-filter export, not current-page export.
- Preserve the exact real route `/api/reports/sales/export`, real XLSX behavior, current visible pagination state, `SalesReportQuery`, and object-shaped `SalesReportData` contract.
- Do not address the review's three Minor findings in this round unless the Important fix makes a tiny directly necessary adjustment.
- Do not perform persistent database writes, migrations, Docker rebuilds, deployment, or remote operations.

## Verification And Report Contract

- Run the new regression test in RED before implementation and retain the failure evidence.
- After the fix, run the amended report/Mock test files and the full frontend test suite; run `vue-tsc` and production build if a source type or adapter contract changes.
- Append the fix details, RED/GREEN commands and exact counts to `E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\task-8-report.md`.
- Write raw evidence to uniquely named `task-8-fix-round-1-red.log` and `task-8-fix-round-1-green.log` files in the same workspace.
- Return only status, a one-line test summary, concerns, and the report path.
