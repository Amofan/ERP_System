# Task 10 Fix Round 1 Dispatch

## Inputs

- Requirements: `E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\task-10-brief.md`
- Original report: `E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\task-10-report.md`
- Independent review: `E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\task-10-review.md`
- Fix baseline: `E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\pre-task-10-fix-round-1`

## Required Fixes

Close all three Important findings and the related test-matrix Minor from the independent review.

### 1. Preserve omitted status on update

- Customer, supplier, and user create requests with null status default to `ACTIVE`.
- Update requests with null status retain the stored value, including `DISABLED`.
- Supplied status is persisted with `status.name()`.
- Add failing-before-fix coverage for omitted update status on all three master-data types; retain invalid-enum/no-write coverage.

### 2. Emit `user.role_change` without adding a new public endpoint

- Keep the existing `PUT /api/system/users/{id}` contract.
- Extend the typed `AuditContext` with an `AuditAction` override; do not inspect raw JSON text and do not use request attributes.
- In the user update path, compare the current typed role ID with `request.roleId()`. Set `USER_ROLE_CHANGE` when they differ; otherwise keep the resolver's `USER_UPDATE` action.
- The filter must prefer the typed context action override, then clear it with all other context state.
- Add integration coverage proving both `user.role_change` and ordinary `user.update`, each with the numeric target ID and at most one audit row.

### 3. Record an effective 500 for escaping downstream failures

- Preserve and rethrow the original exception/error.
- If a downstream failure escapes while `response.getStatus()` is still below 400, persist effective status 500 without mutating or replacing the response/failure.
- Keep statuses already produced by Security/MVC error handling.
- Add a filter-level regression that proves original failure propagation and stored status 500.

### 4. Strengthen the audit matrix tests

- Add parameterized resolver coverage for every route/action/target pair in the Task 10 allow-list that has a current endpoint.
- Add focused coverage for create-result and inventory-return target IDs.
- Fault-inject `AuditLogWriter` runtime failure and prove it cannot replace the business response or escaping original failure.
- Prove context target/action/failure state is cleared between requests/filter invocations.

## Verification

Follow RED/GREEN and preserve raw transcripts:

- `task-10-fix-round-1-red.log`
- `task-10-fix-round-1-green.log`

At minimum run the Task 10 integration test, new resolver/filter tests, the existing lookup regression suite, and the affected legacy audit assertion. Run full `mvn test` afterward and report its exact current result; do not modify the two known Dashboard date/range assertions as part of this fix.

Append a `Fix Round 1` section to `task-10-report.md` with changed files, RED/GREEN evidence, full-suite status, self-review, unverified items, and database approval state.

## Constraints

- H2/test profile only.
- No persistent MySQL/Redis writes, migration/DDL, Docker rebuild, deployment, credentials, remote-state changes, or Git claims.
- Keep edits scoped to Task 10 findings and tests.
