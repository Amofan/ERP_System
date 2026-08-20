# Task 5 Fix Round 1 Dispatch

Fix every finding from the independent Task 5 review with TDD and preserve all already-passing behavior.

## Findings To Fix

1. **Critical: cost must never become sales price.** `RecordDrawer.vue` currently assigns product `unitCost` to order-item `unitPrice` when a product is selected. Remove that behavior. Product selection may update only the product identity/label and other non-price display facts. A new item starts without a selling price; an existing user-entered selling price must not be overwritten.
2. **Important: Mock salesperson IDs and labels are incoherent.** Sales seed rows must derive both `salespersonId` and salesperson label from the same current user records used by the `salespersons` lookup. Selecting an option by ID must filter exactly the rows represented by that option label. Do not maintain independent ID and label cycles.
3. **Important: add load-bearing regression tests.** Add focused tests proving:
   - choosing a product with `unitCost` does not populate or overwrite `unitPrice`;
   - repeated loads for the same lookup during one open session share one Promise/call, while reset/close allows a fresh call;
   - Mock salesperson lookup ID and label are coherent, and ID filtering produces the same report result as its corresponding legacy salesperson label;
   - report filters send numeric `customerId`, numeric `salespersonId`, string `category`, and use legacy `customer` only for free text;
   - preserve the existing field-level error/retry, no-empty-ID submit, label fallback, inactive reference, dynamic options, and REPORT_VIEWER tests.

## Constraints

- Read `task-5-brief.md`, `task-5-report.md`, and `task-5-review-package.md` before editing.
- Keep Mock and real option value types aligned: ID values are numbers, category is string.
- Keep lookup refresh-per-open, same-open Promise reuse, and close/reset semantics.
- Do not introduce dependencies or unrelated UI refactors.
- Do not run real/Compose E2E or access persistent MySQL/Redis/Docker/migrations/deployment/remote state.

## Evidence And Report

- Save failing regression evidence to `task-5-fix-round-1-red.log`.
- Save final targeted/full frontend verification to `task-5-fix-round-1-green.log`.
- Run at minimum the affected Vitest files, full `npm test -- --run`, `npx vue-tsc -b --pretty false`, and `npm run build`.
- Append a complete `Fix Round 1` section to `task-5-report.md` with changed files, RED/GREEN results, requirement mapping, self-review, and remaining limitations.
- Return only status, one-line tests, changed files, and concerns.
