# Task 5 Fix Round 2 Scoped Review Package

## Scope

Re-review only the residual Important finding about Mock salesperson duplicate labels and insufficient all-option coverage. Return `ADDRESSED` or `OPEN`, cite current absolute file paths and tight line numbers, and report any new Critical/Important regression.

## Required Behavior

- Every ACTIVE Mock user remains a salesperson lookup option.
- Each option has numeric user ID value, user `realName` label, and username code.
- Mock active-user `realName` values are deterministic and unique, without collapsing distinct users.
- Sales rows derive ID and label from the exact same user object.
- Tests assert labels are unique and compare ID-vs-legacy-label report results for every selectable option, including users with no orders.

## Inputs

- `task-5-fix-round-2-dispatch.md`
- `task-5-fix-round-2-red.log`
- `task-5-fix-round-2-green.log`
- `task-5-report.md`, section `Fix Round 2`
- `erp-web/src/mock/seed.ts`
- `erp-web/src/mock/service.ts`
- `erp-web/tests/mock-service.test.ts`

## Controller Fresh Verification

Executed on August 14, 2026:

- `npm test -- --run tests/mock-service.test.ts`: 7/7 passed.
- Full Vitest: 6 files, 19/19 passed.
- `npx vue-tsc -b --pretty false`: exit 0.
- `npm run build`: exit 0; only existing Rollup annotation and chunk-size warnings.

Review only. Do not edit files or rerun tests. Do not touch persistent or remote state.
