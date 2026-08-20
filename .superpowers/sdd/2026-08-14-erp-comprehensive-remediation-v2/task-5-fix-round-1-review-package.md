# Task 5 Fix Round 1 Scoped Review Package

## Scope

Re-adjudicate the three Task 5 review findings only. Return `ADDRESSED` or `OPEN` for each, cite current absolute file paths and tight line numbers, and report any new Critical/Important regression introduced by the fixes.

## Findings

1. Product selection assigned `unitCost` to `unitPrice`, violating the explicit selling-price boundary.
2. Mock sales `salespersonId` and salesperson label were derived from different identities, so selected-ID filtering did not match the displayed user.
3. Load-bearing tests were missing for price preservation, same-session Promise sharing/reset, report ID/text payloads, and Mock ID/label coherence.

## Files And Evidence

- Requirements: `task-5-brief.md`
- Initial review inputs: `task-5-review-package.md`
- Fix instructions: `task-5-fix-round-1-dispatch.md`
- Implementer report: `task-5-report.md`, section `Fix Round 1`
- RED evidence: `task-5-fix-round-1-red.log`
- GREEN evidence: `task-5-fix-round-1-green.log`
- Production: `erp-web/src/components/common/RecordDrawer.vue`, `erp-web/src/mock/seed.ts`, `erp-web/src/mock/service.ts`, `erp-web/src/views/reports/sales.vue`, `erp-web/src/composables/useLookupOptions.ts`
- Tests: `erp-web/tests/record-drawer.test.ts`, `erp-web/tests/use-lookup-options.test.ts`, `erp-web/tests/mock-service.test.ts`, `erp-web/tests/sales-report.test.ts`

## Controller Fresh Verification

Executed on August 14, 2026 after the fix implementer finished:

- Affected Vitest: 4 files, 14 tests passed.
- Full Vitest: 6 files, 19 tests passed.
- `npx vue-tsc -b --pretty false`: exit 0.
- `npm run build`: exit 0; only existing Rollup annotation and chunk-size warnings.

## Constraints

- Review only; do not edit files or rerun tests.
- Cost remains informational; sales price remains user input.
- Mock salesperson option ID/label and report filtering must describe the same user.
- No persistent service, Docker, migration, deployment, credentials, or remote-state operation is permitted.
