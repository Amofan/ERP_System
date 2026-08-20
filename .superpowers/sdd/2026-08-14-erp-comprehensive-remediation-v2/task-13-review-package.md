# Task 13 Review Package

## Review Scope

Review only Task 13: the shared real-API fixture and the seven missing real-adapter business-flow families.

Read these files first:

1. `task-13-brief.md` - exact requirements.
2. `task-13-dispatch.md` - implementation boundaries and safety constraints.
3. `task-13-report.md` - implementer evidence and the inventory investigation concern.
4. `task-13-controller-verification.md` - fresh controller cleanup and independent verification.
5. `task-13-review-package.diff` - complete `pre-task-13` to `post-task-13` no-index source diff.

## Binding Constraints

- Use only the Playwright-managed Spring Boot `test` profile with in-memory H2; do not use Compose, Docker, persistent MySQL/Redis, migration, DDL, rebuild, deployment, or remote state.
- Preserve `test.describe.configure({ mode: 'serial' })`, one Playwright worker, unique data, and cleanup through existing safe APIs or H2 process teardown.
- Expected 4xx/5xx responses must be allowed only inside a scoped method/path/status assertion window; unexpected page errors, console errors, or API errors must still fail the test.
- Cover purchase approve/receive/duplicate receive, inventory `+3/-2`/overdraw/compensation, the complete production workflow, receivable `0.01`/overpayment, customer and supplier lifecycle/reference protection/dynamic Lookup, and user role visibility/token invalidation/password reset.
- Keep the existing single-role product behavior and do not modify Task 11 entity timestamps or persistent database state.
- The repository root has no Git metadata; snapshots and `git diff --no-index` are the source comparison.

## Evidence

- RED: `task-13-red-proof.log` - the first meaningful customer/supplier UI failure.
- Implementer final evidence: `task-13-green-proof.log` - post-investigation full real-adapter run, 12/12.
- Controller final evidence: `task-13-controller-verification.md` - after diagnostic cleanup, fresh real-adapter 12/12 and `vue-tsc` exit 0.
- Raw controller GREEN: `task-13-controller-green-proof.log` - final cleaned and review-fixed source, 12/12 with one worker.
- Post snapshot: `post-task-13/`.
- Complete source diff: `task-13-review-package.diff`.
- `data-test.sql` is unchanged from the pre snapshot.

## Required Review Questions

- Does every planned business family have create/change/reload/error-path evidence at the correct API/UI boundary?
- Are generated records unique and safely cleaned where a valid reversal/delete exists, with non-reversible records confined to the disposable H2 process?
- Does `monitorUnexpectedIssues` match exactly one expected method/path/status response without hiding extra or unrelated failures?
- Can the expected-error window miss late console errors because of its fixed wait or accidentally absorb an unrelated same-endpoint failure?
- Do the user tests genuinely use independent contexts and prove single-role visibility, old-token invalidation, reset-password login, and cleanup?
- Does the inventory test now prevent duplicate stock-in requests and verify request body, response values, refreshed state, overdraw immutability, and compensation without debug-only writes?
- Are the production action assertions strict enough to prove only legal actions remain after every refresh, including the completed state?
- Did the task introduce brittle selectors, stale assumptions, sensitive-data leakage, scope creep, or regressions in the existing six real-adapter tests?

## Review Contract

Do not edit source and do not rerun the already-reported suites. Write the independent review to `task-13-review.md` with:

- separate spec-compliance and task-quality verdicts;
- findings ordered Critical, Important, Minor;
- precise absolute file/line references;
- explicit open counts and whether Task 13 may be checkpointed;
- a direct assessment of the unresolved historical `+6` trigger and whether the retained assertions are sufficient to proceed;
- anything not verifiable from the diff/evidence marked as such rather than assumed.

## Fix-Round Re-Review

The initial `task-13-review.md` reported Critical 0, Important 3, Minor 1. A scoped re-review must verify:

- API network console de-duplication is tied to an observed path/status response and cannot hide unrelated errors;
- the report-viewer sidebar proves the complete allowed and denied menu set;
- the reset-password context is monitored and asserted clean;
- raw final-source GREEN evidence now exists;
- no new Critical or Important issue was introduced by these fixes.
