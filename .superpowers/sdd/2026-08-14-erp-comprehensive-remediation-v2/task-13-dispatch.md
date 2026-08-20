# Task 13 Dispatch

Read `task-13-brief.md` first; it is the exact requirements source and contains the values and workflows to implement.

## Context

- Tasks 0-12 and Task 11 preparation are complete. Task 11 persistent Steps 7-10 remain approval-gated and are unrelated to this task.
- The standard real-adapter config already starts Spring Boot with the isolated H2 `test` profile on port 18080 and Vite real mode on port 5174.
- Existing real-adapter coverage includes route rendering, dashboard range behavior, sales order persistence, report filtering/export/empty state, and the fixed report-viewer fixture. Preserve those flows while adding the seven missing business families.
- Task 12 centralized navigation in `navigationPages`, added route-aware Header behavior, and retained the existing single-role model.
- The backend entity still intentionally uses the pre-persistent-migration `SalesOrderItem` shape. Do not modify that entity or introduce Task 11 timestamp columns into the ordinary H2 fixture.

## Required Workflow

- Extract `loginAs`, `monitorUnexpectedIssues`, and `uniqueName` into the planned fixture before expanding the suite.
- Add the new browser flows incrementally and run the smallest relevant real-adapter slice while developing; capture the first meaningful failing run in `task-13-red-proof.log`.
- Expected 4xx/5xx responses must be explicitly scoped to an assertion window in the monitor. Do not globally ignore an endpoint or status.
- Keep `test.describe.configure({ mode: 'serial' })`, one Playwright worker, and unique test data. Clean through existing safe APIs where allowed; let the isolated H2 profile restart discard records that cannot be safely cleaned.
- After targeted slices pass, run `npm run test:e2e:real` once as the final implementer GREEN and capture it in `task-13-green-proof.log`.
- Also run `npx vue-tsc --noEmit -p tsconfig.app.json` and the smallest backend test/compile command needed if `data-test.sql` or test startup behavior changes.
- Write the full implementation report to `task-13-report.md`.

## Scope and Safety

- Planned source scope is `erp-web/e2e/real-adapter.spec.ts`, new `erp-web/e2e/fixtures/real-api.ts`, `erp-web/playwright.real.config.ts`, and `erp-server/src/test/resources/data-test.sql`.
- If a new E2E exposes a production-code defect outside those files, stop and report `DONE_WITH_CONCERNS` or `BLOCKED` with the failing evidence instead of silently widening implementation scope.
- Do not start Compose, Docker, MySQL, or Redis. Do not run migration/DDL, rebuild images, deploy, modify remote state, or touch the persistent volumes.
- Do not place tokens, password payloads, cookies, or credentials in reports/proof logs. Sanitize generated evidence mechanically if a tool emits them.
- The root is not a Git repository; do not commit. Use `pre-task-13` as the comparison base.

## Report Contract

Return `DONE`, `DONE_WITH_CONCERNS`, `NEEDS_CONTEXT`, or `BLOCKED`. Record changed files, exact RED/GREEN commands and results, each business flow and error-path assertion, cleanup/isolation behavior, issue-monitor outcome, any production gap uncovered, unverified items, and confirmation that only isolated H2 real-adapter services were used.
