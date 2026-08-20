# Task 5 Fix Round 2 Dispatch

Resolve the one residual Important finding from the scoped re-review.

## Residual Finding

Mock salesperson lookup exposes every ACTIVE user, but repeated `realName` labels make the legacy salesperson-name filter ambiguous. A selectable duplicate-name user can have no ID-matched orders while its legacy label matches another user's orders. The current regression checks only the first option.

## Required Fix

1. Keep `/salespersons` semantics aligned with the real contract: every ACTIVE Mock user remains selectable, `value` is the numeric user ID, `label` is that user's `realName`, and `code` is username.
2. Make Mock seed user `realName` values deterministic and unique while preserving natural display names for the first occurrence. Do not hide active users, collapse distinct IDs, or change the lookup label away from `realName`.
3. Keep sales rows deriving `salespersonId` and salesperson label from the exact same user object.
4. Strengthen the regression to validate every selectable salesperson (including options with no orders): filtering by its numeric ID must equal filtering by its unique legacy label. Also assert selectable labels are unique so the compatibility comparison is meaningful.
5. Preserve all Task 5 behavior and tests, especially price isolation, dynamic lookups, report parameter types, error/retry, inactive references, and reset semantics.

## Evidence And Verification

- Save RED evidence to `task-5-fix-round-2-red.log`.
- Save GREEN evidence to `task-5-fix-round-2-green.log`.
- Run affected tests, full `npm test -- --run`, `npx vue-tsc -b --pretty false`, and `npm run build`.
- Append a complete `Fix Round 2` section to `task-5-report.md`.
- Do not run real/Compose E2E or touch persistent services, Docker, migrations, deployment, credentials, or remote state.
