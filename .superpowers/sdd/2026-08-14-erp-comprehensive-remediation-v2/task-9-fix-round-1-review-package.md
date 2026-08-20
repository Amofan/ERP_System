# Task 9 Fix Round 1 Review Package

## Scope

Re-review only the open Important finding from:

- `E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\task-9-review.md`
- Fix dispatch: `E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\task-9-fix-round-1-dispatch.md`

The finding was that real export failures produced duplicate notifications and the shared interceptor replaced the original `AxiosError`, losing status/code/config/cause context.

## Diff And Evidence

- Base snapshot: `E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\post-task-9`
- Fixed snapshot: `E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\post-task-9-fix-round-1`
- Fix-only no-index diff: `E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\task-9-fix-round-1-review-package.diff`
- RED: `E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\task-9-fix-round-1-red.log`
- GREEN: `E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\task-9-fix-round-1-green.log`
- Updated report: `E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\task-9-report.md`

## Reported Results

- RED: 6/12 failed, proving duplicate messages and replacement of Blob JSON, timeout, network, and 401 Axios errors.
- Targeted request/export Vitest: 13/13 passed.
- Full Vitest: 79/79 passed.
- `vue-tsc`: passed.
- Production build: passed with existing dependency/chunk warnings.
- Isolated-H2 download E2E: 1/1 passed.

## Required Disposition

Report `ADDRESSED` or `OPEN` for the original Important finding with exact current file/line evidence. Verify that:

1. Real Blob JSON, timeout, ordinary network, and 401 failures preserve the original Axios error identity and diagnostic fields.
2. Each real failure displays exactly one message; page catches do not duplicate interceptor notifications.
3. Mock/local export failures still display exactly one page-owned message.
4. Rejected business and report exports restore the busy state, while the existing synchronous duplicate-click guard remains intact.
5. The fix introduces no new Critical or Important regression and does not alter the single client, exact routes, auth cleanup, 205-row Mock export, filenames, or Task 8 report contract.

Do not reopen the independent E2E stat/XLSX-signature Minor unless this fix diff worsens it. Return open severity counts and `APPROVED` or `CHANGES_REQUESTED`. Write the complete scoped re-review to `E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\task-9-fix-round-1-review.md` and return only the verdict, counts, and report path.
