# Task 4 Implementer Dispatch

Work in `E:\erp-houtai-management-system`.

Read first: `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-4-brief.md`. It is the exact requirements and acceptance criteria.

This task follows Task 1 shared `LookupOptionVO`/`DictionaryOptionVO` and Task 3's ID-based, VO-only response boundaries. Implement Task 4 only. Use TDD: add `LookupControllerIntegrationTest`, run it to record the expected RED, then implement the lookup endpoints and rerun GREEN plus the full backend suite.

Important constraints:

- Do not touch persistent MySQL/Redis, Docker state, migrations, DDL, deployment, Git remote state, or credentials.
- Maven tests may write only to the isolated test database configured by the repository.
- All keyword SQL must use parameter binding; cap results at 100 and order exact matches first.
- Keep the permission matrix and endpoint paths exactly as specified in the brief.
- `SysUserRequest` changes to `departmentId` and `roleId`; validate department existence and ACTIVE role by ID.
- Add `customerId` and `salespersonId` to `PageQuery` while retaining the documented legacy name parameters.
- Update affected existing backend tests when the intentional user-request contract change requires it.
- Preserve Task 3's deterministic, batched system-user role projection.

Write the full implementation/test/self-review report to `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-4-report.md` and return only status, one-line test summary, and concerns.
