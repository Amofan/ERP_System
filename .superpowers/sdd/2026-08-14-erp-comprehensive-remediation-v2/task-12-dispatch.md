# Task 12 Dispatch

Read `task-12-brief.md` first; it is the exact requirements source.

## Context

- Tasks 0-11 preparation are complete; Task 11 persistent phase remains gated and is unrelated to this frontend task.
- The current Header still uses an `ElMessage` search placeholder and static fake notifications.
- Several pages already have partial loading/disabled behavior. Preserve working behavior and close only the missing duplicate-submit/accessibility/state gaps required by the brief.
- Reuse the existing `/api/auth/change-password` adapter/store path. Do not invent a profile-edit endpoint or backend search/notification contract.

## Required workflow

- Create `erp-web/tests/accessibility-and-busy.test.ts` first and capture the required RED at `task-12-red-proof.log`.
- Implement the smallest coherent changes across the brief's listed files.
- Extend `e2e/visual-matrix.spec.ts` only for the `names|keyboard|actions` acceptance slice.
- Run the targeted Vitest and Playwright commands from the brief; also run full Vitest, `vue-tsc`, and production build if the targeted checks pass.
- Write the implementation report to `task-12-report.md` and GREEN transcript(s) to `task-12-green-proof.log`.

## Constraints

- Keep the existing ERP visual language and header dimensions; no landing-page redesign or new dependency.
- Accessible names must be stable Chinese names and keyboard paths must exercise real actions.
- Busy state must be keyed to the actual request/action and restored in `finally`, including failures.
- Do not weaken existing Task 5-9 lookup, validation, report, or export behavior and tests.
- Do not start Compose, connect to persistent MySQL/Redis, rebuild/deploy images, or change remote state.
- Root has no Git metadata; do not commit. Use `pre-task-12` as the comparison base.

## Report contract

Return `DONE`, `DONE_WITH_CONCERNS`, `NEEDS_CONTEXT`, or `BLOCKED`. Record changed files, exact RED/GREEN/full verification results, E2E server/adapter mode, accessibility and duplicate-submit coverage, unverified items, and confirmation that no persistent database/Compose/deployment action occurred.
