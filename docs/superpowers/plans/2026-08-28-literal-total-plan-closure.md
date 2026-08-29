# ERP Literal Total Plan Closure Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use `superpowers:subagent-driven-development` (recommended) or `superpowers:executing-plans` to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Close the 17 strict evidence and literal-contract gaps found by the 2026-08-28 audit without rewriting the 2026-08-14 historical record or performing unapproved persistent-database actions.

**Architecture:** Retain the existing Vue 3, Spring Boot, Flyway, Playwright, and audit-document structure. Build a dated current-evidence layer, formally decide the sales product lookup contract, make Compose login acceptance deterministic, and make the current documentation/scan/manifest chain internally consistent. Historical reports remain immutable snapshots with visible dates and pointers to the current canonical audit.

**Tech Stack:** PowerShell 7, Java 17/Maven, Vue 3/TypeScript, Vitest, Playwright, Docker Compose, MySQL 8.4, Flyway, Markdown.

## Global Constraints

- Preserve the `[x]` and `[ ]` states in `docs/superpowers/plans/2026-08-14-erp-comprehensive-remediation-v2.md`; do not bulk-check or rewrite historical execution marks.
- Treat `docs/audits/2026-08-28-total-plan-literal-audit.md` as the canonical present-tense audit until a later dated audit replaces it.
- Do not run `docker compose down -v`, delete volumes, apply persistent Flyway migrations, restore backups, deploy, or rebuild images under this plan.
- `AtomicUpdateMySqlRegressionTest` is excluded until its command, rollback behavior, expected tables, and audit-write impact are restated and the user gives a separate confirmation for that run.
- Compose E2E is authorized local acceptance, but it logs in and therefore updates the test administrator's `last_login_at`/`updated_at` and appends `auth.login`; do not use it for business writes.
- Run Mock, isolated-H2 real-adapter, and Compose Playwright suites serially.
- Never print secret values or matching secret text. Scan output may contain only rule id, path, line number, and classification.

---

### Task 1: Rebuild A Literal Current Baseline

**Files:**
- Create: `docs/audits/2026-08-28-total-plan-current-manifest.ps1`
- Create: `docs/audits/2026-08-28-total-plan-current-file-manifest.txt`
- Create: `docs/audits/2026-08-28-total-plan-current-baseline.md`
- Modify: `docs/audits/2026-08-27-erp-total-plan-fact-matrix.md`

**Interfaces:**
- Produces a deterministic manifest of current source/config/document files for `docs`, `erp-web`, `erp-server`, and `sql`.
- Produces one dated baseline table used by Tasks 4 and 6.

- [ ] **Step 1: Add a manifest script with the literal source-tree boundary**

From repository root, enumerate `docs`, `erp-web`, `erp-server`, and `sql` recursively. Include tests, root configuration files `README.md`, `docker-compose.yml`, `.env.example`, and `.gitignore`. Exclude only dependency/generated or artifact directories: `node_modules`, `target`, `dist`, `test-results`, `playwright-report`, `artifacts`, `coverage`, `.superpowers`, `backups`, and `dumps`. Emit sorted UTF-8 lines in this exact shape:

```text
relative/path<TAB>bytes<TAB>sha256
```

The script must calculate the output in memory before writing it and exclude its own output file, so a second run without source changes produces byte-identical results.

- [ ] **Step 2: Prove manifest determinism and complete scope**

Run:

```powershell
powershell -ExecutionPolicy Bypass -File docs/audits/2026-08-28-total-plan-current-manifest.ps1
$first = (Get-FileHash docs/audits/2026-08-28-total-plan-current-file-manifest.txt -Algorithm SHA256).Hash
powershell -ExecutionPolicy Bypass -File docs/audits/2026-08-28-total-plan-current-manifest.ps1
$second = (Get-FileHash docs/audits/2026-08-28-total-plan-current-file-manifest.txt -Algorithm SHA256).Hash
if ($first -ne $second) { throw 'Manifest is not deterministic' }
Select-String -Path docs/audits/2026-08-28-total-plan-current-file-manifest.txt -Pattern '^erp-web/tests/dashboard\.test\.ts\t'
```

Expected: matching hashes and one `erp-web/tests/dashboard.test.ts` entry.

- [ ] **Step 3: Record one bounded current baseline**

Write `2026-08-28-total-plan-current-baseline.md` with the manifest hash/count, `git rev-parse --is-inside-work-tree`, `docker compose ps`, Actuator health, Redis `PONG`, read-only `REPORT_VIEWER` condition, report/visual authority links, state-matrix source link, and scan-result link from Task 5. Every command must have date, exit code, and a no-write statement.

- [ ] **Step 4: Correct the fact matrix without changing source-plan history**

Update only the current-status columns in the 130-row fact matrix: Task 0 Steps 1/2/7, Task 5 Step 2, Task 11 Steps 7-10, Task 14 Step 10, and Task 15 Steps 1/3/5/8-12 must match the 2026-08-28 literal audit. Add a dated correction note explaining that matrix status, not historical plan checkboxes, changed.

### Task 2: Resolve The Sales Product Lookup Contract

**Files:**
- Create: `docs/audits/2026-08-28-sales-order-product-lookup-decision.md`
- Modify, branch A: `erp-web/src/components/common/RecordDrawer.vue`
- Modify, branch A: `erp-web/tests/record-drawer.test.ts`
- Modify, branch B: `erp-web/src/components/common/RecordDrawer.vue`
- Modify, branch B: `erp-web/tests/record-drawer.test.ts`
- Modify: `docs/audits/2026-08-27-erp-total-plan-fact-matrix.md`

**Decision gate:** The product owner must select one behavior before code is changed. The recommended choice is **branch A, retain `finished-products`**, because sales lines should only select saleable finished goods; it is a narrower, deliberate deviation from the 2026-08-14 wording. Branch B restores the literal `products` lookup and permits every active product type.

- [ ] **Step 1: Write the decision record before modifying behavior**

Record the source-plan sentence, current `RecordDrawer.vue:176` behavior, API endpoint semantics, why the selection affects sales-order validity, decision owner/date, and one selected branch. The record must explicitly say whether raw materials/components may be selected in sales orders.

- [ ] **Step 2A: Preserve finished-goods-only selection when branch A is approved**

Keep the sales drawer lookup list as `['customers', 'finished-products']`. Add assertions that the request sequence contains `finished-products`, does not substitute generic `products`, and that a non-finished item cannot appear in the sales selector. Add a visible field help/empty-state message that says only sellable finished products are available, using the existing Element Plus form-feedback pattern.

Run:

```powershell
cd erp-web
npm test -- --run tests/record-drawer.test.ts tests/lookups.test.ts tests/mock-service.test.ts
```

Expected: the selected contract passes and there is no raw-ID fallback after lookup load failure.

- [ ] **Step 2B: Restore generic-product selection when branch B is approved**

Change the sales drawer lookup list to `['customers', 'products']`, update the drawer test to assert `products`, and remove any finished-goods-only help text. Retain disabled-item display and load-failure behavior.

Run:

```powershell
cd erp-web
npm test -- --run tests/record-drawer.test.ts tests/lookups.test.ts tests/mock-service.test.ts
```

Expected: the literal source-plan lookup contract passes and no legacy static options are used.

- [ ] **Step 3: Register the approved outcome**

Update the fact matrix and literal audit addendum with the approved branch, its test result, and the exact compatibility effect. Do not label the unselected branch as implemented.

### Task 3: Make Timestamp And Historical-Status Documentation Unambiguous

**Files:**
- Modify: `README.md`
- Modify: `docs/audits/2026-08-14-plan-compliance-audit.md`
- Modify: `docs/audits/2026-08-14-remediation-verification.md`
- Modify: `docs/audits/2026-08-15-persistent-environment-manifest.json`
- Create: `docs/audits/2026-08-28-current-status-pointer.md`

**Interfaces:**
- `README.md` points readers to the canonical current audit and describes timestamp semantics.
- Historical reports retain their historical facts while declaring their status labels date-bound.

- [ ] **Step 1: Add the exact append-only timestamp explanation**

In README and the 42-chapter audit, add one identical factual paragraph:

```text
inventory_transaction and sys_audit_log are append-only records and intentionally contain created_at only. sales_order_item can be rebuilt when its parent sales order changes, so it contains both created_at and updated_at.
```

Verify the wording against `erp-server/src/main/resources/db/migration/V1__baseline_schema.sql` and `sql/schema.sql`; do not add an `updated_at` column to the append-only tables.

- [ ] **Step 2: Label former environment claims as historical snapshots**

Near each 2026-08-15 `FULL_ENVIRONMENT_VERIFIED` value, add a dated scope label stating it describes the 2026-08-15 execution window only. Add a direct pointer to `2026-08-28-total-plan-literal-audit.md` for present-tense status. Preserve the original result and date instead of changing it to a new result.

- [ ] **Step 3: Replace the obsolete manifest identity with a current pointer**

Keep `2026-08-15-persistent-environment-manifest.json` as a historical snapshot but add a `currentStatusPointer` field containing `docs/audits/2026-08-28-total-plan-current-baseline.md`. Add a matching prose note that its former workspace path and count are historical, not current checkout facts.

- [ ] **Step 4: Validate documentation statements against source paths**

Run:

```powershell
Select-String -Path README.md,docs/audits/2026-08-14-plan-compliance-audit.md -Pattern 'inventory_transaction.*append-only|sys_audit_log.*append-only|sales_order_item.*updated_at'
Select-String -Path erp-server/src/main/resources/db/migration/V1__baseline_schema.sql,sql/schema.sql -Pattern 'CREATE TABLE IF NOT EXISTS inventory_transaction|CREATE TABLE IF NOT EXISTS sys_audit_log|CREATE TABLE IF NOT EXISTS sales_order_item'
```

Expected: both documentation files contain the timestamp rule, and both schemas show only `created_at` for the first two tables and both columns for `sales_order_item`.

### Task 4: Make Compose Login Acceptance Deterministic

**Files:**
- Modify: `erp-web/e2e/compose-smoke.spec.ts`
- Create: `docs/audits/2026-08-28-compose-login-stability.md`
- Modify: `docs/audits/2026-08-27-erp-total-plan-fact-matrix.md`

**Interfaces:**
- `login(page)` waits for the concrete `POST /api/auth/login` response before testing navigation.
- Failure output distinguishes a pending request, non-success HTTP response, and navigation failure.

- [ ] **Step 1: Add a focused failing login-wait regression**

Extract the login-response predicate into a local helper and test it with a Playwright route that delays a successful login response longer than five seconds but less than the configured Axios request timeout. The old navigation-only sequence must fail this regression because it advances before the response is known.

- [ ] **Step 2: Await and assert the login HTTP response**

Update `login(page)` so it registers the response wait before clicking and asserts HTTP 200 before waiting for `/dashboard`:

```ts
const loginResponse = page.waitForResponse((response) =>
  response.url().endsWith('/api/auth/login') &&
  response.request().method() === 'POST',
)
await page.getByRole('button', { name: '登录' }).click()
expect((await loginResponse).status()).toBe(200)
await expect(page).toHaveURL(/\/dashboard$/, { timeout: 15_000 })
```

Keep the visible administrator-name assertion. Do not raise the Axios timeout or suppress an API error in `monitor(page)`.

- [ ] **Step 3: Run the focused stability proof**

Run serially:

```powershell
cd erp-web
npx playwright test e2e/compose-smoke.spec.ts --grep 'dashboard' --repeat-each=5
npm run test:e2e:compose
```

Expected: every repeated Dashboard run and the complete 12-route suite exit 0. This is an authorized login/audit-write operation; capture only counts, exit codes, route names, and screenshots, never tokens or response bodies.

- [ ] **Step 4: Diagnose before changing timeouts again if a run fails**

For any failure, record response status, elapsed time, final URL, button loading state, relevant backend log correlation data after redaction, and Compose health. Change code only after distinguishing a request delay, HTTP error, routing issue, or service health failure. Add the resulting evidence to `2026-08-28-compose-login-stability.md`.

### Task 5: Rebuild The Current Scan, Manifest, And Evidence Chain

**Files:**
- Create: `docs/audits/2026-08-28-total-plan-scan.ps1`
- Create: `docs/audits/2026-08-28-total-plan-scan-allowlist.md`
- Create: `docs/audits/2026-08-28-total-plan-scan-results.md`
- Modify: `docs/audits/2026-08-27-erp-total-plan-fact-matrix.md`
- Modify: `docs/audits/2026-08-28-total-plan-literal-audit.md`

**Interfaces:**
- Scanner output contains `rule`, `path`, `line`, and `classification` only.
- The allowlist classifies intentional test/header-redaction candidates by exact path and line, with a reason and review date.

- [ ] **Step 1: Implement a self-excluding, bounded scanner**

Reuse the Task 1 file inventory rather than a broad recursive string scan. Construct marker patterns from fragments so the script and plan are not self-matches. Run three rule groups: unfinished implementation markers, known historical hard-coded lookup/dashboard values, and secret signatures. Never print matching lines.

- [ ] **Step 2: Classify every candidate rather than forcing a zero count**

For each candidate, place it in exactly one category: `confirmed-issue`, `intentional-test-fixture`, `documented-local-example`, or `requires-human-review`. An allowlist entry must name a fixed file path, line number, rule id, rationale, and 2026-08-28 review date. A candidate lacking all five fields remains `requires-human-review`.

- [ ] **Step 3: Validate scanner reproducibility and disclosure bounds**

Run:

```powershell
powershell -ExecutionPolicy Bypass -File docs/audits/2026-08-28-total-plan-scan.ps1
Get-Content docs/audits/2026-08-28-total-plan-scan-results.md | Select-String -Pattern 'Bearer\s+[A-Za-z0-9_-]{20,}|password\s*[:=]\s*[^$\{]'
```

Expected: the scanner completes, the results contain no matched secret text, and the second command returns no line. A nonzero candidate count is acceptable only when every candidate is classified or left explicitly unresolved.

- [ ] **Step 4: Publish the current evidence chain**

Update the fact matrix and literal audit with manifest hash/count, scan counts by classification, stable Compose result from Task 4, and links to the dated baseline, scan, and login-stability reports. Do not overwrite the 2026-08-14 or 2026-08-15 manifests.

### Task 6: Run The Final Safe Gate And Record Any Approval Block

**Files:**
- Modify: `docs/audits/2026-08-27-erp-total-plan-fact-matrix.md`
- Modify: `docs/audits/2026-08-28-total-plan-literal-audit.md`
- Create: `docs/audits/2026-08-28-literal-total-plan-verification.md`
- Modify: `docs/audits/2026-08-14-remediation-checkpoints.md`

**Interfaces:**
- Final verification reports C/H/P totals for all 130 steps and clearly identifies the remaining approval-gated item, if any.

- [ ] **Step 1: Run non-persistent verification in serial order**

Run:

```powershell
cd erp-server
mvn test
mvn -Dtest=FlywayMigrationMySqlTest test
cd ../erp-web
npm test
npx vue-tsc --noEmit -p tsconfig.app.json
npm run build
npm run test:e2e
npm run test:e2e:real
npm run test:e2e:compose
```

Expected: every command exits 0. Record test counts, skips, warnings, and the stated H2/Mock/Compose boundaries. Do not run these Playwright commands concurrently.

- [ ] **Step 2: Re-run read-only service and Flyway checks**

Run the current read-only recheck script, `docker compose ps`, Actuator health, and Redis PING. Verify V1-V4 success and `sales_order_item` timestamp columns with SELECT-only queries. Record `sys_audit_log` only as mutable audit state, not as a stable business-count assertion.

- [ ] **Step 3: Stop at the persistent atomic-test approval gate unless separately approved**

Before `AtomicUpdateMySqlRegressionTest`, present the exact command, that it writes test rows inside transactions then rolls back, expected business-table invariants, audit/log effects, and the recovery action if rollback verification fails. Run it only after the user explicitly authorizes this single current run. Do not expose any `MYSQL_TEST_*` value.

- [ ] **Step 4: Perform the 130-step final reconciliation**

Review every matrix row against the source-plan line, test output, current artifact, and documentation statement. Retain H for historic RED/freeze/checkpoint items; change P to C only when the literal requirement and its current evidence are both satisfied. For history that cannot be reproduced, record an approved historical-evidence boundary instead of manufacturing a completion claim.

- [ ] **Step 5: Run final repository hygiene checks**

Run:

```powershell
git diff --check
git diff -- docs/audits/2026-08-28-total-plan-literal-audit.md docs/superpowers/plans/2026-08-28-literal-total-plan-closure.md
git status --short
```

Expected: no whitespace diagnostics in the task files. Treat unrelated existing working-tree changes as user-owned and leave them untouched.

## Closure Criteria

This plan may describe the total plan as strict-current only when the full Compose suite is stable, the sales lookup decision is recorded and implemented, the timestamp exception is documented, the current manifest/scan/report are reproducible, the legacy reports have visible historical labels and a current pointer, and the 130-step matrix contains no unresolved non-gated P state. The persistent atomic regression remains explicitly approval-gated rather than silently skipped.

## Execution Status / 2026-08-28

This execution status records the approved work completed against this plan. It does not alter the historical `[x]` or `[ ]` marks in the 2026-08-14 source plan.

| Plan task | Execution result | Evidence |
|---|---|---|
| Task 1 | Complete: literal recursive manifest, deterministic proof, bounded baseline, and current matrix correction completed. | `docs/audits/2026-08-28-total-plan-current-manifest.ps1`; `docs/audits/2026-08-28-total-plan-current-baseline.md` |
| Task 2 | Complete with approved branch A: sales orders use `finished-products`; raw materials and components are excluded. Branch B remains unselected. | `docs/audits/2026-08-28-sales-order-product-lookup-decision.md`; `erp-web/tests/record-drawer.test.ts` |
| Task 3 | Complete: timestamp semantics and historical-status pointers are documented without altering schema. | `README.md`; `docs/audits/2026-08-28-current-status-pointer.md` |
| Task 4 | Complete: Compose login waits for and validates the login response; delayed-login regression and full authorized suite passed. | `docs/audits/2026-08-28-compose-login-stability.md`; `docs/audits/2026-08-28-literal-total-plan-verification.md` |
| Task 5 | Complete: bounded scanner classifications are reproducible and the final manifest/scanner evidence chain is recorded. | `docs/audits/2026-08-28-total-plan-scan-results.md`; `docs/audits/2026-08-28-total-plan-current-baseline.md` |
| Task 6 | Complete except the specified persistent atomic-test approval gate. All non-persistent suites and read-only service/Flyway checks passed; `AtomicUpdateMySqlRegressionTest` was not run. | `docs/audits/2026-08-28-literal-total-plan-verification.md`; `docs/audits/2026-08-28-total-plan-literal-audit.md` |

**Current reconciliation:** C = 88, H = 41, P = 1. The single P is Task 15 Step 3, an approval-gated persistent-MySQL test rather than an unresolved implementation defect. No follow-up implementation plan is generated for that gate because it cannot proceed until a separately authorized run is requested.
