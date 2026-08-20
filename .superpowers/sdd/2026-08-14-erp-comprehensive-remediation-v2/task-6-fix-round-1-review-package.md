# Task 6 Fix Round 1 Review Package

## Inputs

- Original review: `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-6-review.md`
- Fix dispatch: `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-6-fix-round-1-dispatch.md`
- RED summary: `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-6-fix-round-1-red.log`
- GREEN transcript: `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-6-fix-round-1-green.log`
- Updated report: `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-6-report.md`

## Finding Mapping

### Important 1 - Status Injection

- Implementation: `erp-web/src/mock/service.ts:229-232`.
- Tests: `erp-web/tests/mock-service.test.ts:88-99`.
- Expected: changed status is rejected before merge/commit for sales, purchase, and production; unchanged hydrated status remains compatible.

### Important 2 - Stock-Out Browser Boundary

- Implementation: `erp-web/src/components/common/BusinessTablePage.vue:39-44`, `:106-116`, `:183-184`.
- Tests: `erp-web/tests/business-table-page.test.ts:183-215`.
- Expected: input max is current `availableQuantity`; direct submission bypass with a larger value does not call `apiAdapter.action`.

### Important 3 - Receivable Precision

- Implementation: `erp-web/src/mock/service.ts:101-102`, `:267-276`.
- Tests: `erp-web/tests/mock-service.test.ts:120-137`.
- Expected: `1.00 - 0.07 = 0.93`; receiving `0.93` then yields received `1.00`, outstanding `0`, status `PAID`.

### Minor 1 - Empty Sales Items

- Implementation: `erp-web/src/mock/service.ts:115-123`.
- Tests: `erp-web/tests/mock-service.test.ts:50-59`.

### Minor 2 - Coverage

- Purchase/production rendered matrix: `erp-web/tests/business-table-page.test.ts:119-158`.
- `RELEASED` adapter propagation/rendering: `erp-web/tests/business-table-page.test.ts:159-181`.
- `RELEASED` Mock result: `erp-web/tests/state-matrix.test.ts:28-35`.
- Receivable bounds and double-submit: `erp-web/tests/business-table-page.test.ts:217-264`.
- Repeated receive, illegal start, and illegal deletes: `erp-web/tests/mock-service.test.ts:61-86`, `:101-118`.

## Fresh Verification

- Targeted Vitest: 5 files, 52/52 passed.
- Full Vitest: 8 files, 56/56 passed.
- `vue-tsc`: exit 0.
- Production build: exit 0; existing warnings only.
- Mock Playwright: 4/4 passed.

## Review Request

Re-review the original three Important and two Minor findings against current source and tests. Report each as `ADDRESSED` or still open, then identify any new Critical/Important regression. No persistent database, Docker, deployment, migration, credential, or remote-state operation is permitted.

