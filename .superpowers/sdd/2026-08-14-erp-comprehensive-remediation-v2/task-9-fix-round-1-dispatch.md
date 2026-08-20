# Task 9 Fix Round 1

## Open Important Finding

From `task-9-review.md`:

> `erp-web/src/utils/request.ts:68-75`, `erp-web/src/components/common/BusinessTablePage.vue:65`, `erp-web/src/views/reports/sales.vue:98` - Real export failures are notified once by the shared response interceptor and again by the page catch. The interceptor also rejects `new Error(message)`, discarding the original `AxiosError` code, response status/headers, config, and cause. This violates the required single-notification error chain and removes actionable diagnostics.

## Required Fix

- Establish one explicit notification owner so one failed real export produces exactly one user-visible message, including timeout and 401 paths.
- Preserve the original Axios diagnostic context when normalizing the user-facing message. Callers must still be able to inspect status/code/cause or the original Axios error.
- Preserve Mock export error feedback even though Mock calls do not traverse the Axios interceptor.
- Add focused regression tests for rejected business and report exports that prove busy state recovers and the message is displayed exactly once.
- Add request-layer assertions that normalized errors retain their original Axios status/code or cause, including a normal network-error case.
- Keep the single Axios instance, exact real routes, Blob JSON message extraction, auth cleanup, synchronous busy guard, 205-row Mock export, filenames, and Task 8 report contracts unchanged.
- Do not address the independent E2E file-stat/XLSX-signature Minor in this round.
- Do not perform persistent database writes, migrations, Docker rebuilds, deployment, credentials, or remote operations.

## Verification And Report Contract

- Demonstrate a focused RED against the current duplicate-message/context-loss behavior before implementation.
- After the fix, run `tests/request.test.ts` and `tests/export.test.ts`, then the full frontend suite, `vue-tsc`, production build, and the isolated-H2 `download` E2E.
- Append the fix details and exact RED/GREEN results to `E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\task-9-report.md`.
- Write raw evidence to `task-9-fix-round-1-red.log` and `task-9-fix-round-1-green.log` in the same workspace.
- Return only status, a one-line test summary, concerns, and the report path.
