# Task 9 Review Package

## Requirements

- Task brief: `E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\task-9-brief.md`
- Implementer report: `E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\task-9-report.md`

## Change Evidence

- Pre-task snapshot: `E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\pre-task-9`
- Post-task snapshot: `E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\post-task-9`
- No-index diff: `E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\task-9-review-package.diff`
- RED transcript: `E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\task-9-red-proof.log`
- GREEN transcript: `E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\task-9-green-proof.log`

The repository root is not a Git repository. Review the no-index snapshot diff and current source directly; do not expect commits or `git status` evidence.

## Binding Constraints

- `requestBlob(config: AxiosRequestConfig): Promise<Blob>` must reuse the one shared Axios instance, `/api` base URL, 15-second timeout, Bearer token injection, 401 cleanup/login redirect, and normalized error messages.
- Adapter code must not create a second Axios instance or bypass the shared request behavior.
- JSON and Blob requests must share token injection, 401 handling, and message extraction. JSON error Blobs must expose the backend `message`; timeout must use the normalized user-facing timeout message.
- Reports must download through exact `/api/reports/sales/export`; other modules remain `/api/export/{module}`. Real downloads remain XLSX.
- Business and report export buttons must synchronously prevent duplicate requests, show disabled/loading while pending, surface errors, and restore state through `finally`.
- Mock exports must preserve filters, ignore visible pagination, obey the page-size ceiling if aggregating pages, include at least 205 filtered rows in the regression proof, and use filenames ending in `-mock.csv`.
- Task 8 object-shaped `SalesReportData`, visible pagination, four KPI cards, two-series trend, and exact real export route must not regress.
- No persistent database/Redis writes, migrations, Docker rebuilds, deployment, credentials, or remote-state changes belong in this task.

## Reported Verification

- Targeted request/export Vitest: 8/8 passed.
- Full Vitest: 74/74 passed.
- `vue-tsc` and production build: passed with reported pre-existing third-party/chunk warnings.
- Isolated-H2 real download E2E: 1/1 passed.

## Review Focus

1. Verify there is exactly one Axios instance and Blob responses do not accidentally pass through the JSON `ApiResult` success unwrap.
2. Verify Blob JSON parsing, ordinary network errors, timeout, and 401 cleanup/navigation work without duplicate messages, swallowed context, or stale Pinia/localStorage auth state.
3. Verify route composition produces exactly `/api/reports/sales/export` and `/api/export/{module}` rather than doubled or missing `/api` prefixes.
4. Verify both export buttons set a synchronous guard before any await, use disabled/loading, prevent double click, show errors, and always recover.
5. Verify Mock full export reuses the same filter semantics without pagination side effects, returns all 205 records, and cannot silently cap at the visible page or 100 records.
6. Judge whether the tests validate behavior rather than only mock call wiring, and inspect any warnings in the supplied output.

## Required Verdict

Report both spec compliance and code quality. List findings by severity with exact file/line references. Explicitly state open Critical, Important, and Minor counts and whether Task 9 is approved. Write the complete review to `E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\task-9-review.md` and return only the verdict, counts, and report path.
