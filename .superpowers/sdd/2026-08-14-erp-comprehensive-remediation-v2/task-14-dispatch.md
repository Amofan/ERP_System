# Task 14 Dispatch

Read `task-14-brief.md` and Task 14 in the remediation plan before editing. Use the prototype overview as the desktop source of truth and the existing ERP component/design patterns as the implementation language.

## Workflow

- Work only on Task 14 Steps 1-9.
- Preserve all current Task 12/13 behavior and the real-adapter serial configuration.
- Establish manifest, deterministic cropping, configs, stability helpers, actual/diff routing, and structural assertions before changing UI geometry.
- Capture the first meaningful failing visual/structure run as `task-14-red-proof.log`.
- Generate and inspect contact sheets for the ten source crops and the 20 desktop references. Use image inspection, not filenames alone, to prove boundaries and content.
- Iterate one page at a time in the mandated order. Use viewport screenshots and pixel evidence at all three sizes; do not rely on desktop-only success.
- For 390, review candidates first and only then copy/freeze them as approved responsive goldens.
- Keep screenshot thresholds exactly `0.20` and `0.08`; do not add masks unless a truly nondeterministic field cannot be fixed, and document any mask with a locator and reason.
- Run the final Mock visual suite serially and save raw output as `task-14-green-proof.log`.
- Also run `npx vue-tsc --noEmit -p tsconfig.app.json`, the relevant Vitest/full Vitest checks, and `npm run build`. Record exact results in `task-14-report.md`.

## Reviewability

- Keep generated references, actuals, and contact sheets deterministic and inspectable.
- Do not retain ad hoc debug logs, temporary overlays, or failed experimental images outside the designated test-results/evidence paths.
- Root is not a Git repository. Use `pre-task-14` as the base, generate a post snapshot/report, and do not commit.
- Avoid unrelated refactors, dependency additions, or copy changes not required to match the approved prototype/workflow.

## Safety

- Do not run `npm run test:e2e:compose`, `docker compose`, Docker commands, persistent databases, migrations, DDL, rebuilds, deployment, or remote operations.
- Do not execute Task 11 persistent Steps 7-10.
- Return `DONE`, `DONE_WITH_CONCERNS`, `NEEDS_CONTEXT`, or `BLOCKED`. A screenshot mismatch is work to investigate, not permission to weaken the contract.
