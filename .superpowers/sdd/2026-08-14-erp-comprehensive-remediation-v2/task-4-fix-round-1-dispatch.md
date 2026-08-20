# Task 4 Fix Round 1 Dispatch

Read the latest Task 4 reviewer findings in the inherited conversation, plus `task-4-brief.md` and `task-4-report.md`.

Fix all four findings with TDD where feasible:

1. Make category Lookup and every sales-report category consumer use the same trimmed value. Filter with `TRIM(i.category)`, and use the trimmed value for category grouping/display. Add a regression fixture whose stored category has surrounding spaces; selecting the trimmed Lookup value must include it in report summary/detail/category results.
2. Preserve an existing user's status when a PUT omits optional `status`. Creation may default null status to `ACTIVE`; update must not silently reactivate a disabled user.
3. Strengthen `LookupControllerIntegrationTest` so it dynamically creates the active `REPORT_VIEWER` role it asserts, within isolated test state. Respect foreign keys and do not change persistent data or schema.
4. Add update-path coverage for changing department/role IDs, omitting status, inactive role, invalid department, and transactional rollback/no partial mutation.

Keep the seven routes, permissions, parameter binding, 100-row cap, ID-priority report behavior, Task 3's batched user projection, and workbook behavior unchanged. Do not touch persistent MySQL/Redis, Docker, migrations, DDL, deployment, credentials, or remote state.

Record RED and GREEN commands/results in new Task 4 fix-round evidence logs and append a full fix section to `task-4-report.md`. Run targeted Lookup tests, full Maven, and `npx vue-tsc -b --pretty false`. Return only status, one-line tests, changed files, and concerns.
