# Task 6 Fix Round 1

## Scope

1. Reject status injection through normal sales, purchase, or production updates while allowing an unchanged hydrated status value; prove failure is atomic for all three modules.
2. Give stock-out a browser maximum of `availableQuantity` and enforce the same bound in `submitAction` before `apiAdapter.action`.
3. Perform Mock receivable arithmetic in integer cents and prove `0.07 + 0.93` closes a `1.00` receivable exactly.
4. Reject missing/empty Mock sales items before insertion or update.
5. Add the missing high-value regression coverage for repeated purchase receive, illegal production start, action double-submit, and `RELEASED` query propagation/results.

## Verification

```powershell
cd erp-web
npm test -- --run tests/mock-service.test.ts tests/business-table-page.test.ts tests/state-matrix.test.ts
npm test -- --run
npx vue-tsc -b --pretty false
npm run build
npx playwright test e2e/erp.spec.ts
```

No persistent MySQL/Redis, migration/DDL, Docker rebuild, deployment, credential, or remote-state operation is permitted.

