# Task 6 Report - Validation And State Matrix Alignment

## Status

DONE - FIX ROUND 1 APPROVED

## Changed Files

- `erp-web/src/utils/validation.ts` - Shared structured validation, decimal precision checks, whole-form validation, and Element Plus rule conversion.
- `erp-web/src/utils/stateMatrix.ts` - Single sales, purchase, and production edit/delete/workflow matrix.
- `erp-web/src/types/common.ts` - `ValidationRule`, `RowPredicate`, field validation metadata, and row-scoped edit/delete config types.
- `erp-web/src/views/pageConfigs.ts` - Browser validation rules, state-matrix-backed buttons, and the `RELEASED` production filter.
- `erp-web/src/components/common/RecordDrawer.vue` - Submission-boundary validation, field errors, cross-field date revalidation, and exact sales item constraints.
- `erp-web/src/components/common/BusinessTablePage.vue` - Row-level edit/delete predicates and guarded amount/quantity action submission.
- `erp-web/src/mock/service.ts` - Matrix-backed edits/deletes/workflows, record validation, atomic failure paths, and inventory/receivable guards.
- `erp-web/tests/validation.test.ts` - Rule boundaries, invalid-adapter submission protection, and cross-field error rendering.
- `erp-web/tests/state-matrix.test.ts` - Page config and frozen matrix parity for every planned state.
- `erp-web/tests/business-table-page.test.ts` - Row action visibility and action dialog input/submission behavior.
- `erp-web/tests/mock-service.test.ts` - Invalid state, inventory, payment, and non-mutation coverage.
- `erp-web/tests/record-drawer.test.ts` - Required dynamic lookup fields use the shared field-level validation path.
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-6-red-proof.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-6-green-proof.log`

## RED Evidence

The saved initial RED command was:

```powershell
cd erp-web
npm test -- --run tests/validation.test.ts tests/state-matrix.test.ts tests/business-table-page.test.ts tests/mock-service.test.ts
```

It failed against the pre-task implementation because structured validation, row predicates, the shared state matrix, and aligned Mock guards were absent. See `task-6-red-proof.log`.

During controller completion, the invalid drawer regression was tightened so `amount: "-1"` reached the real drawer field; it failed by calling `apiAdapter.create`. A second RED proved reversed dates emitted a record. After the first GREEN pass, `vue-tsc` exposed over-narrow literal tuple types in the matrix, and Mock Playwright exposed the split required-lookup message path. Both failures and their final successful reruns are preserved in `task-6-green-proof.log`.

## Final GREEN Evidence

Commands:

```powershell
cd erp-web
npm test -- --run tests/validation.test.ts tests/state-matrix.test.ts tests/business-table-page.test.ts tests/mock-service.test.ts
npm test -- --run
npx vue-tsc -b --pretty false
npm run build
npx playwright test e2e/erp.spec.ts
```

Final results:

- Targeted Vitest: 4 files, 27/27 passed.
- Full Vitest: 8 files, 36/36 passed.
- `vue-tsc`: exit 0.
- Production build: exit 0; only existing Rollup PURE-comment and chunk-size warnings remain.
- Mock Playwright: 4/4 passed, including ten planned routes, sales drawer validation/query/pagination, desktop/mobile overflow checks, and the persisted initial-password dialog.

## Requirement Mapping

1. Validation rules: quantities require integers of at least 1; money and discount fields enforce configured minimums and decimal precision; discounts are limited to 0.01 through 100; phone fields accept the required mobile or existing landline formats.
2. Cross-field dates: delivery/arrival/end dates compare against their companion start date using the whole reactive form. Either date changing revalidates the dependent field, and submit performs an independent whole-form guard before emitting.
3. Required lookup values: a genuine lookup request failure keeps the retry warning path; a successfully loaded but empty required lookup uses the same field-level required rule as every other field.
4. Sales items: product ID, integer quantity, selling price, and discount are validated before submit. Price requires at least 0.01 with two decimals, and discount requires 0.01 through 100 with two decimals.
5. State matrix: `pageConfigs.ts` and `mock/service.ts` consume the same matrix for sales, purchase, and production edit/delete/action eligibility. Components no longer copy module state arrays.
6. Row controls: desktop and mobile edit/delete/workflow actions are filtered by the row predicate and permission before rendering.
7. Receivable and inventory actions: amount uses min 0.01, precision 2, step 0.01, and outstanding-amount max; quantity requires a positive integer. Confirmation is loading/disabled while submitting, and a second click is ignored.
8. Mock atomicity: illegal edits, deletes, workflow transitions, stock-outs, and receipts throw before `commitRow`; regression tests compare the post-failure record with the original snapshot.
9. Production filtering: the production status selector includes `RELEASED` with the shared `已下达` label; Mock filtering accepts it through the generic status query path.

## Self Review

- Validation and Mock rules use structured numbers/dates and shared helpers rather than ad hoc message-only checks.
- The matrix is typed by exact module keys while its state arrays accept runtime strings, avoiding the previous `as never` escape hatches.
- Invalid form submission does not emit or call the adapter; field errors remain visible and clear when the invalid value is corrected.
- State changes are committed only after transition and payload validation.
- The action dialog maintains stable min/max/precision/step controls and blocks double submission.
- No dependency, backend contract, persistent database state, Docker image, deployment, credential, or remote state was changed.

## Not Verified And Safety Boundaries

- Real-adapter and Compose E2E were not run because Task 6 specifies Mock Playwright here and environment families must remain serial; real business E2E is scheduled for Task 13.
- Persistent MySQL/Redis, migrations/DDL, Docker rebuild, deployment, credentials, and remote state were not accessed.
- Root is not a Git repository, so Git status/diff checks are not applicable. Review uses the pre-task snapshot, no-index diffs, direct source inspection, test evidence, and file manifests.
- Build warnings about third-party PURE annotations and chunks over 500 kB remain unchanged and are outside this task's state/validation scope.

## Fix Round 1

### Review Findings Addressed

1. Normal sales, purchase, and production updates now reject a payload that changes `status`, preserve the current status even when an unchanged hydrated value is present, and fail before mutation.
2. Stock-out now exposes `max=availableQuantity` and `submitAction` enforces the same maximum before calling the adapter.
3. Mock receivable comparisons, accumulation, balance calculation, and paid-state detection now use integer cents; `1.00` split into `0.07` and `0.93` closes exactly.
4. Mock sales create/update now requires a non-empty `items` array before item validation.
5. Coverage now includes purchase and production rendered controls for every frozen state, repeated receive, illegal start, purchase/production illegal delete, stock-out adapter blocking, receivable bounds/double-submit, and `RELEASED` query propagation plus Mock results.

### Fix Round Evidence

- RED summary: `task-6-fix-round-1-red.log`.
- Latest targeted Vitest: 3 files, 45/45 passed.
- Latest scoped Task 6 Vitest: 5 files, 55/55 passed.
- Latest full Vitest: 8 files, 59/59 passed.
- `npx vue-tsc -b --pretty false`: exit 0.
- `npm run build`: exit 0; only existing third-party annotation and chunk-size warnings.
- Mock Playwright: 4/4 passed.
- GREEN transcript: `task-6-fix-round-1-green.log`.

### Final Review

- The original three Important findings and the empty-sales-items Minor are `ADDRESSED`.
- The final test-precision Minor is `ADDRESSED` after exact workflow-action, unchanged-status hydration, and `0.01` payment-boundary assertions were added.
- Independent scoped re-review found 0 new Critical and 0 new Important findings.
- Final verdict: `APPROVED`; see `task-6-fix-round-1-review.md`.
