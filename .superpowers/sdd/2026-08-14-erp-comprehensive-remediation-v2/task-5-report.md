# Task 5 Report - Frontend Dynamic Lookups

## Status

DONE

## Changed Files

- `erp-web/src/api/lookups.ts` - Lookup API client for Mock and real `/api/lookups/*` endpoints.
- `erp-web/src/composables/useLookupOptions.ts` - Drawer-scoped lookup state, request sharing, retry, and close cleanup.
- `erp-web/src/types/common.ts` - `LookupKey`, extended `OptionItem`, and `FieldConfig.lookup` / `displayKey`.
- `erp-web/src/views/pageConfigs.ts` - Dynamic customer, supplier, role, and department field definitions; user VO label columns.
- `erp-web/src/components/common/RecordDrawer.vue` - Dynamic lookup loading, field-level retry, label-first view mode, disabled legacy references, and product lookup items.
- `erp-web/src/views/reports/sales.vue` - Remote customer suggestions and lookup-backed category/salesperson filters.
- `erp-web/src/mock/seed.ts` - Numeric role/department/salesperson IDs, product lookup facts, and `REPORT_VIEWER` seed role.
- `erp-web/src/mock/service.ts` - Dynamic lookup derivation, reference label synchronization, and ID-based report filters.
- `erp-web/tests/lookups.test.ts` - Static option removal and `REPORT_VIEWER` coverage.
- `erp-web/tests/record-drawer.test.ts` - Drawer lookup lifecycle, failure/retry, and empty-ID submission guard coverage.
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-5-red-proof.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-5-green-proof.log`

`BusinessTablePage.vue` required no change: it already passes `config.formFields` directly to `RecordDrawer`, so the extended `FieldConfig` contract flows through unchanged.

## RED Evidence

Command:

```powershell
cd erp-web
npm test -- --run tests/lookups.test.ts tests/record-drawer.test.ts
```

Result: FAIL as expected. The saved output shows static customer options in `pageConfigs.ts`, missing `mockService.lookup`, and the missing `@/api/lookups` client. See `task-5-red-proof.log` (`EXIT_CODE=1`).

## GREEN Evidence

Commands:

```powershell
cd erp-web
npm test -- --run tests/lookups.test.ts tests/record-drawer.test.ts tests/mock-service.test.ts
npx vue-tsc -b --pretty false
```

Result: PASS. Vitest reports 3 files and 12 tests passed; `vue-tsc` exited 0. See `task-5-green-proof.log` (`VITEST_EXIT_CODE=0`, `VUE_TSC_EXIT_CODE=0`).

## Requirement Mapping

1. Static form options: sales customer, purchase supplier, and user role/department now declare only numeric-ID lookups; regression tests verify no static `options` remain. The Mock role lookup includes `REPORT_VIEWER`.
2. Drawer loading/errors: opening a sales drawer loads `customers` and `products`; a single drawer session shares a pending/resolved Promise by lookup key. Failed lookups show field-level `名称加载失败` and `重试`; required lookup IDs and order item IDs cannot be submitted empty.
3. No stale cache: `RecordDrawer` resets lookup state when it closes and reloads on every subsequent opening. Tests assert the second opening triggers both lookup requests again.
4. View/edit labels: view mode prefers `displayKey` labels (`customerName`, `supplierName`, `roleName`, `departmentName`), then lookup labels, and never falls back to exposing a raw reference ID. Component tests cover the no-label lookup failure path and confirm that ID `42` is not exposed. Missing active options with an existing VO label render as local disabled options for editing referenced values; a component test asserts the inactive customer option is disabled, and product items use the same behavior.
5. Report filters: category has string values, salesperson has numeric values, customer suggestion selection sends `customerId`, and unchanged typed text remains the compatible `customer` parameter. Mock reporting applies `customerId` and `salespersonId` while retaining legacy text filters.
6. Mock lookups: customers, suppliers, products, categories, roles, departments, and salespersons are dynamically derived from current Mock business rows. Numeric values are retained for entity lookups and string values for categories; product facts include code, unit cost, available quantity, category, and disabled state.

## Self Review

- Loading: selects show their native loading state; the order item product picker uses the same state.
- Empty: selects use explicit no-data copy and keep required values unset until the user chooses an option.
- Error/retry: drawer fields and report filters show `名称加载失败` with a retry action.
- Disabled: server/Mock disabled flags are passed to options; legacy referenced customer/supplier/product labels are preserved as local disabled values.
- Labels: normal view fields favor Task 3 VO labels before lookup fallback; raw IDs are not rendered for lookup fields.
- Value types: entity lookup values are numbers in Mock and real paths; categories remain strings.
- Hardcoded options: audit found none of the former five-company or role form arrays in `pageConfigs.ts`, `RecordDrawer.vue`, or the sales report filters.

## Not Verified and Safety Boundaries

- Real backend, Compose E2E, persistent MySQL/Redis, Docker, migrations/DDL, deployment, credentials, and remote state were not accessed, per task boundary.
- No browser E2E/manual screenshot run was performed. Component tests cover drawer interaction and the TypeScript build validates the report integration; report filter interaction remains outside this task's explicitly prohibited real/Compose E2E scope.
- Workspace root is not a Git repository, so Git diff/status checks are not applicable.

## Fix Round 1

### Status

DONE

### Changed Files

- `erp-web/src/components/common/RecordDrawer.vue` - Product lookup selection now updates only item identity/label. New line items have an empty selling price, totals tolerate that empty value, and save validation rejects it.
- `erp-web/src/mock/seed.ts` - Sales rows now derive both `salespersonId` and legacy salesperson label from the same active user rows.
- `erp-web/tests/record-drawer.test.ts` - Regression coverage for new/edited selling-price preservation when selecting a product with a `unitCost`.
- `erp-web/tests/use-lookup-options.test.ts` - Regression coverage for same-session Promise sharing and reset-triggered refresh.
- `erp-web/tests/mock-service.test.ts` - Regression coverage that salesperson ID filtering equals its legacy label filter.
- `erp-web/tests/sales-report.test.ts` - Report filter payload type and selected-vs-free-text customer coverage.
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-5-fix-round-1-red.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-5-fix-round-1-green.log`

### RED Evidence

Command:

```powershell
cd erp-web
npm test -- --run tests/record-drawer.test.ts tests/use-lookup-options.test.ts tests/mock-service.test.ts tests/sales-report.test.ts
```

Result: FAIL as expected. The saved evidence shows product selection overwriting a new selling price with `unitCost` (`120.00`) and salesperson ID filtering returning a different report from the selected option's legacy label. See `task-5-fix-round-1-red.log` (`EXIT_CODE=1`).

### GREEN Evidence

Commands:

```powershell
cd erp-web
npm test -- --run
npx vue-tsc -b --pretty false
npm run build
```

Result: PASS. Full Vitest reports 6 files and 19 tests passed; type checking and production build each exited 0. See `task-5-fix-round-1-green.log` (`VITEST_EXIT_CODE=0`, `VUE_TSC_EXIT_CODE=0`, `BUILD_EXIT_CODE=0`).

### Requirement Mapping

1. Product cost is informational only: `chooseProduct` no longer assigns `unitCost` to `unitPrice`; the selected product changes only `itemId` and `productName`. A new row begins with no selling price and existing entered price remains unchanged. The regression test asserts both cases.
2. Salesperson coherence: seed creation builds users first, chooses active salesperson user records once, and uses those exact records for every sales row's ID and legacy label. Mock report results now match whether filtered by lookup ID or matching legacy label.
3. Lookup lifecycle: the new composable test proves repeated same-key loads return one Promise and one lookup call until `reset`; reset permits a fresh request, preserving refresh-per-open/close semantics.
4. Report filter contract: component coverage proves free customer text sends only legacy `customer`, selected customer sends numeric `customerId`, salesperson sends numeric `salespersonId`, and category remains a string.
5. Prior coverage remains: dynamic options, `REPORT_VIEWER`, field error/retry, empty-ID prevention, label fallback, inactive-reference disabled options, and no-raw-ID view behavior all remain in the full green suite.

### Self Review

- `unitCost` has no assignment path to `unitPrice` in the drawer.
- Empty selling price is displayed as empty, contributes zero to the preview total, and is rejected before submit.
- Salesperson row label and ID are selected from the same user object; no independent three-item label/ID cycles remain.
- Customer, salesperson, category values retain their required number/number/string types across the tested payload and Mock paths.
- No global lookup cache or external dependency was introduced.

### Remaining Limitations And Safety Boundaries

- Real/Compose E2E, persistent MySQL/Redis, Docker, migration/DDL, deployment, credentials, and remote state were not accessed.
- `npm run build` retains existing Rollup annotation and chunk-size warnings; it completed successfully and this round did not alter bundling strategy.
- The workspace root is not a Git repository; Git diff/status checks remain unavailable.

## Fix Round 2

### Status

DONE

### Changed Files

- `erp-web/src/mock/seed.ts` - Deterministic unique Mock user real names: the first occurrence keeps its natural display name, later occurrences receive a numeric suffix. Sales rows continue to use the exact selected user object for both `salespersonId` and legacy salesperson label.
- `erp-web/tests/mock-service.test.ts` - Regression now covers every selectable ACTIVE salesperson, checks lookup-to-user field correspondence, unique labels, and equivalence of numeric ID vs legacy label report filtering, including users with no orders.
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-5-fix-round-2-red.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-5-fix-round-2-green.log`

### RED Evidence

Command:

```powershell
cd erp-web
npm test -- --run tests/mock-service.test.ts
```

Result: FAIL as expected. The lookup exposed 33 active users but only 8 unique labels, making legacy-name filtering ambiguous. See `task-5-fix-round-2-red.log` (`EXIT_CODE=1`).

### GREEN Evidence

Commands:

```powershell
cd erp-web
npm test -- --run
npx vue-tsc -b --pretty false
npm run build
```

Result: PASS. Full Vitest reports 6 files and 19 tests passed; type checking and production build each exited 0. See `task-5-fix-round-2-green.log` (`VITEST_EXIT_CODE=0`, `VUE_TSC_EXIT_CODE=0`, `BUILD_EXIT_CODE=0`).

### Requirement Mapping

1. Every ACTIVE Mock user remains present in the `salespersons` lookup with numeric `value`, `realName` label, and username code. The test cross-checks every option against the active user list.
2. User display names are deterministic and unique. The first natural name is unchanged; duplicate instances use a deterministic numeric suffix instead of collapsing or hiding IDs.
3. Sales seed rows still derive ID and legacy label from the same salesperson user object.
4. The regression uses every selectable salesperson concurrently. It proves unique labels and ID-filter/report equality with the matching legacy-name filter, including zero-order results.
5. All prior Task 5 coverage remains green: price isolation, lookup lifecycle/reset, report parameter types, field-level errors/retry, disabled inactive references, label fallbacks, and dynamic lookup contracts.

### Self Review

- Active users were neither hidden nor deduplicated; only repeated display labels were disambiguated.
- Lookup label remains `realName`; code remains username; value remains numeric ID.
- Legacy salesperson filtering is now unambiguous in Mock data, making the compatibility path a meaningful equivalent of ID selection.
- No API contract, dependency, or external-state behavior changed.

### Remaining Limitations And Safety Boundaries

- Real/Compose E2E, persistent MySQL/Redis, Docker, migrations/DDL, deployment, credentials, and remote state were not accessed.
- `npm run build` continues to emit existing Rollup annotation and chunk-size warnings; it exits successfully and this round does not alter bundling strategy.
- The workspace root is not a Git repository; Git diff/status checks remain unavailable.
