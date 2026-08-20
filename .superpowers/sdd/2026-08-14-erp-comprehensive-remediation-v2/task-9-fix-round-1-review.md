# Task 9 Fix Round 1 Scoped Re-review

## Verdict

- **Original Important finding:** ADDRESSED
- **Spec compliance:** APPROVED
- **Code quality:** APPROVED
- **Overall:** APPROVED
- **Open scoped findings:** Critical 0 / Important 0 / Minor 0

The fix establishes one notification owner for real request failures, preserves the original `AxiosError` object and diagnostic fields, retains page-owned Mock/local error feedback, and restores both export buttons after rejection. No new Critical or Important regression is visible in the fix-only diff or current source.

## Original Important Finding

### ADDRESSED: duplicate real-export messages and discarded Axios context

Current evidence:

- `E:\erp-houtai-management-system\erp-web\src\utils\request.ts:9-12` records notified request-error objects in a `WeakSet` and exposes an identity-based lookup.
- `E:\erp-houtai-management-system\erp-web\src\utils\request.ts:72-81` normalizes the message onto the original Axios error, marks that same object as notified, displays one interceptor-owned message, performs 401 cleanup/navigation, and rejects the unchanged error object. It no longer constructs a replacement `Error`.
- Because the same object is rejected, Axios `code`, `response.status`, headers, config, cause, and `AxiosError` identity remain available to callers. The focused tests verify object identity and fields for JSON Blob, timeout, and ordinary network failures, plus Axios identity/status/code for 401 (`E:\erp-houtai-management-system\erp-web\tests\request.test.ts:55-129`).
- The business and report page catches now suppress only errors already notified by the request layer, while still displaying unmarked Mock/local errors (`E:\erp-houtai-management-system\erp-web\src\components\common\BusinessTablePage.vue:59-69`; `E:\erp-houtai-management-system\erp-web\src\views\reports\sales.vue:92-102`).
- Focused component tests prove exactly one message and enabled-state recovery for real Blob JSON, real timeout, real 401, and Mock/local rejection (`E:\erp-houtai-management-system\erp-web\tests\export.test.ts:188-268`).

The WeakSet approach does not retain errors strongly and avoids adding public marker properties to Axios errors. The notification check is based on the exact rejected object, matching the preserved-identity implementation.

## Regression Checks

- The synchronous duplicate-click guard remains before the first await in both export handlers (`E:\erp-houtai-management-system\erp-web\src\components\common\BusinessTablePage.vue:59-63`; `E:\erp-houtai-management-system\erp-web\src\views\reports\sales.vue:92-96`). Both retain `finally` recovery (`BusinessTablePage.vue:69`; `sales.vue:102`).
- Frontend source still contains exactly one `axios.create`, with `/api` and 15000ms timeout (`E:\erp-houtai-management-system\erp-web\src\utils\request.ts:8`).
- Adapter route composition is unchanged: report export uses `/reports/sales/export`, other modules use `/export/{module}`, and both pass through `requestBlob` (`E:\erp-houtai-management-system\erp-web\src\api\adapter.ts:142-146`).
- The fix-only diff does not alter auth logout behavior, Mock filtering/export, filenames, `SalesReportData`, KPI/trend rendering, or pagination.
- Current versions of all nine review-package files match the `post-task-9-fix-round-1` snapshot by SHA-256.

## Test Quality And Evidence

- The RED transcript records 6/12 failures against the old implementation, specifically exposing duplicate real notifications and replacement of Blob JSON, timeout, ordinary network, and 401 Axios errors.
- The GREEN transcript records targeted request/export Vitest 13/13, full Vitest 79/79, `vue-tsc` exit 0, production build exit 0, and isolated-H2 download E2E 1/1.
- The added tests exercise actual shared response-interceptor behavior through an Axios adapter, rather than only checking mock call wiring. Rejected component paths assert message count and button recovery.
- Build output contains the previously reported third-party PURE-comment and large-chunk warnings; Playwright contains `NO_COLOR`/`FORCE_COLOR` environment warnings. None is introduced by this scoped fix or indicates a functional failure.
- No suite was rerun during this read-only re-review; conclusions use the supplied RED/GREEN transcripts, fix-only diff, fixed snapshot, and current source.

## Scope Note

The pre-existing E2E file-stat/XLSX-signature Minor was explicitly excluded from this fix round and was not modified or reopened. It is therefore not included in the scoped open counts. The earlier failure-path test-gap Minor is addressed by the new rejected business/report export coverage.

## Assessment

**Disposition:** APPROVED

**Original Important finding:** ADDRESSED

**Open scoped counts:** Critical 0, Important 0, Minor 0

**Reasoning:** Real export errors now produce one notification while preserving the original Axios diagnostic object; Mock/local errors remain visible once; rejected exports recover busy state; and the fix leaves all bound Task 9 and Task 8 contracts unchanged.
