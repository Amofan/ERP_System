# Task 12 Review Package

## Review Scope

Review only Task 12: Header behavior, stable accessible names, request-level busy/disabled guards, receivable statistics states, and report-detail empty state.

Read these files first:

1. `task-12-brief.md` - exact requirements.
2. `task-12-dispatch.md` - implementation constraints and boundaries.
3. `task-12-report.md` - implementer claims and test evidence.
4. `task-12-controller-verification.md` - fresh controller verification.
5. `task-12-review-package.diff` - complete `pre-task-12` to `post-task-12` no-index diff.

## Binding Constraints

- Preserve the existing ERP visual language and header dimensions; add no dependency, landing-page redesign, or unrelated business module.
- Stable accessible names must be Chinese and keyboard paths must exercise real actions.
- Header search is route-level only, sourced from router/menu metadata, and must not invent backend business-record search.
- Profile behavior is summary-only; password change must reuse the existing `/api/auth/change-password` contract; notifications without backend data must show an explicit empty state.
- Busy state must prevent concurrent duplicate requests for save, delete, status actions, export, and receivable payment and must restore through `finally`, including failures.
- Receivable statistics must have fixed-height loading and retryable error states; zero sales-report details must use the shared empty state.
- Mock, real-adapter, and Compose E2E families must run serially. This task must not start Compose or touch persistent MySQL/Redis.
- The repository root has no Git metadata; snapshots and `git diff --no-index` are the source comparison.

## Evidence

- RED: `task-12-red-proof.log` - 4 expected failures, 3 passes.
- Implementer GREEN: `task-12-green-proof.log` - targeted 7/7, Mock Playwright 3/3, full Vitest 86/86, type check and build pass.
- Controller GREEN: `task-12-controller-verification.md` - fresh targeted 7/7, Mock Playwright 3/3, full Vitest 86/86, `vue-tsc` exit 0, build exit 0.
- Post snapshot: `post-task-12/`.
- Complete source diff: `task-12-review-package.diff`.

## Required Review Questions

- Does the search index consistently use authorized route/menu metadata, produce accessible results, and navigate without fake business search?
- Are Header, sidebar, notification, profile, password, logout, full-screen, and applications controls correctly named and keyboard operable?
- Can any synchronous double invocation still pass a busy guard before the flag/map is set, or can a failure leave controls stuck?
- Are record-keyed status actions isolated so one row does not block unrelated rows or allow a duplicate request for the same row/action?
- Does the password path preserve the existing backend URL and Mock behavior without exposing credentials or inventing profile editing?
- Are Skeleton/Error/Empty states stable, retryable where required, and free of layout collapse?
- Do the tests assert actual behavior and pending-promise concurrency rather than only checking component implementation details?
- Did the task introduce regressions, scope creep, unstable accessibility names, misleading static data, or sensitive-data exposure?

## Review Contract

Do not edit source and do not rerun the already-reported suites. Write the independent review to `task-12-review.md` with:

- separate spec-compliance and task-quality verdicts;
- findings ordered Critical, Important, Minor;
- precise absolute file/line references;
- explicit open counts and whether Task 12 may be checkpointed;
- any requirement that cannot be verified from the diff marked as such rather than silently assumed.
