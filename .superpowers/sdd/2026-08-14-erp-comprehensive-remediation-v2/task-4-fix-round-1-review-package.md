# Task 4 Fix Round 1 Scoped Review Package

## Review Scope

Re-review only the four findings from the initial Task 4 review. For each finding, return `ADDRESSED` or `OPEN`, cite current file/line evidence, and report any new Critical/Important regression introduced by these fixes.

## Requirements And Prior Findings

- Task brief: `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-4-brief.md`
- Initial review verdict and findings: agent report retained in the parent task; the exact fix instructions are in `task-4-fix-round-1-dispatch.md`.
- Implementer report: `task-4-report.md`, section `Fix Round 1: Reviewer Findings`.

The four findings to adjudicate are:

1. Lookup returns trimmed categories while report filtering/grouping used raw category values.
2. Updating a disabled user with omitted optional `status` reactivated the user.
3. The Lookup test relied on seeded `REPORT_VIEWER` instead of creating the active role inside isolated test state.
4. User ID contract lacked update, role/department change, failure rollback, and omitted-status coverage.

## Production And Test Files

- `erp-server/src/main/java/com/example/erp/reports/service/impl/SalesReportServiceImpl.java`
- `erp-server/src/main/java/com/example/erp/system/service/impl/SysUserServiceImpl.java`
- `erp-server/src/test/java/com/example/erp/lookup/LookupControllerIntegrationTest.java`

## Evidence Files

- `task-4-fix-round-1-red.log`
- `task-4-fix-round-1-green.log`
- `task-4-report.md`

## Controller Fresh Verification

Executed on August 14, 2026 after the implementer finished:

- `mvn -Dtest=LookupControllerIntegrationTest test`: exit 0; 9 tests, 0 failures, 0 errors, 0 skipped.
- `mvn test`: exit 0; 55 tests, 0 failures, 0 errors, 3 external-MySQL-gated tests skipped.
- `npx vue-tsc -b --pretty false`: exit 0; no diagnostics.

## Constraints

- Repository root is not a Git work tree, so review current scoped files and the evidence package directly.
- Do not edit files or run tests during this review.
- No persistent MySQL/Redis access, Docker action, migration, DDL, deployment, credentials, or remote-state operation is permitted.
