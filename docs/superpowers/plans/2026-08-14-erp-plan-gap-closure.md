# ERP Plan Gap Closure Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

> **文档状态（2026-08-26）：** 历史计划，已由后续产品/BOM计划与审计替代，不应被当作当前待办。本文不根据后续通过结果回填其历史复选框；当前可复核状态见 `docs/audits/2026-08-26-plan-code-line-audit.md` 与 `docs/audits/2026-08-26-generic-product-bom-gap-closure-verification.md`。

**Goal:** Close every mandatory gap identified by the 2026-08-14 line-by-line compliance audit, then produce repeatable functional and visual evidence without changing unconfirmed ERP business rules.

**Architecture:** Preserve the existing Vue configuration-driven pages and Spring Boot module boundaries. Add typed contracts at API boundaries, load dictionary/relationship options through the existing Mock/real adapter, align browser and backend validation/state rules, and extend tests before claiming completion. Database structure changes are isolated behind a migration task and require a separate execution approval.

**Tech Stack:** Vue 3, Vite, TypeScript, Pinia, Vue Router, Element Plus, ECharts, Axios, Vitest, Playwright, Java 17, Spring Boot 3.5, Spring Security, MyBatis-Plus, MySQL 8.4, Redis 7.4, Apache POI, Docker Compose.

## Global Constraints

- Preserve the ten routes and menu order from baseline lines 51-79.
- Preserve 208 px desktop Sidebar, 64 px desktop Header, 20 px page padding, 16 px gaps, and 6-8 px radii.
- Keep Mock and real modes behind the same page-facing adapter; page components must not branch on transport except export format behavior.
- Do not add automatic sales/receivable, purchase/inventory, or production/inventory links until product rules are approved.
- Do not execute DDL, migration, destructive SQL, volume deletion, image rebuild, deployment, commit, or push without the applicable explicit approval.
- Do not claim 1:1 fidelity until ten-page reference crops, target viewports, and visual thresholds pass.
- Every task ends with fresh, targeted verification. Full-suite verification is Task 11.

---

## File Map

| Area | Files created or changed | Responsibility |
|---|---|---|
| Lookup contracts | `erp-server/src/main/java/com/example/erp/lookup/controller/LookupController.java`, `erp-server/src/main/java/com/example/erp/lookup/service/LookupService.java`, `erp-server/src/main/java/com/example/erp/lookup/service/impl/LookupServiceImpl.java`, `erp-server/src/main/java/com/example/erp/lookup/vo/LookupOptionVO.java`, `erp-web/src/api/lookups.ts`, `erp-web/src/types/lookups.ts` | Enabled customers, suppliers, products, roles, departments, categories, and salespeople. |
| Typed responses | `erp-server/src/main/java/com/example/erp/dashboard/vo/`, `erp-server/src/main/java/com/example/erp/reports/vo/`, `erp-server/src/main/java/com/example/erp/sales/vo/`, `erp-server/src/main/java/com/example/erp/system/vo/`, plus the owning service assemblers | Prevent Entity/Map leakage and satisfy response VO constraint. |
| Page validation/state | `erp-web/src/types/common.ts`, `erp-web/src/views/pageConfigs.ts`, `erp-web/src/components/common/RecordDrawer.vue`, `erp-web/src/components/common/BusinessTablePage.vue`, `erp-web/src/mock/service.ts`, `erp-web/tests/` | Domain validation, label display, state-aware actions, Mock parity. |
| Reports | `erp-web/src/api/adapter.ts`, `erp-web/src/views/reports/sales.vue`, `erp-server/src/main/java/com/example/erp/reports/controller/SalesReportController.java`, `erp-server/src/main/java/com/example/erp/reports/service/impl/SalesReportServiceImpl.java`, `erp-server/src/test/java/com/example/erp/ErpApiIntegrationTest.java`, `erp-web/e2e/real-adapter.spec.ts` | KPI contract, exact route, trend, pagination, Empty, export. |
| Dashboard | Dashboard service/VO, adapter, view, tests | Real MoM, real center value, controlled range. |
| HTTP/export | `erp-web/src/utils/request.ts`, `erp-web/src/api/adapter.ts`, `erp-web/tests/request.test.ts`, `erp-web/e2e/real-adapter.spec.ts` | One error/token/timeout path for JSON and blob. |
| Audit | audit action model/resolver/filter and tests | Target IDs, stable action codes, failure coverage, redaction. |
| Visual proof | `erp-web/playwright.config.ts`, `erp-web/playwright.real.config.ts`, `erp-web/playwright.compose.config.ts`, `erp-web/e2e/visual-matrix.spec.ts`, `erp-web/e2e/compose-smoke.spec.ts`, `docs/audits/visual-baseline-manifest.json`, prototype crops | 1600/1920/390 repeatable comparison. |
| Schema policy | `erp-server/pom.xml`, `erp-server/src/main/resources/application.yml`, `erp-server/src/main/resources/db/migration/`, `docker-compose.yml`, `README.md` | Versioned upgrades; execution remains gated. |

## Task 1: Codify Prototype-First Report and Visual Acceptance

**Files:**
- Create: `docs/decisions/2026-08-14-report-and-visual-authority.md`
- Modify: `docs/audits/2026-08-14-plan-compliance-audit.md`

**Interfaces:**
- Consumes: baseline lines 718-730, the prototype overview, current report implementation.
- Produces: fixed KPI labels/keys, trend series types, reference crop rules, and screenshot thresholds used by Tasks 5 and 10.

- [ ] **Step 1: Record the fixed authority rule exactly**

Create the decision record with this content and no alternate production mode:

```markdown
## Authority
- The prototype image is authoritative for visible layout, module presence, KPI labels, and chart composition.
- Written requirements remain authoritative for behavior, APIs, validation, security, persistence, and fields not contradicted by the prototype.

## Sales report
- Visible KPI order: salesAmount, costAmount, grossProfit, grossMargin.
- Monthly trend: salesAmount bars plus costAmount line.
- orderCount and averageOrderValue remain backend response fields and testable data; do not add extra prototype-absent KPI cards.

## Visual threshold
- Target viewports: 1600x900, 1920x1080, 390x844
- Playwright image comparison: threshold 0.20 and maxDiffPixelRatio 0.08.
- The source overview is cropped per page and resized to the target viewport before comparison.
- Dynamic masks are prohibited unless the manifest identifies a genuinely nondeterministic region and explains why it cannot be made deterministic.
```

- [ ] **Step 2: Apply the rule to the audit**

Keep chapter 12 Partial for route, pagination, and Empty-State gaps. Do not list the prototype KPI set or bar-plus-line chart as a defect.

- [ ] **Step 3: Verify decision completeness**

Run:

```powershell
Select-String -Path docs/decisions/2026-08-14-report-and-visual-authority.md -Pattern 'prototype image is authoritative','salesAmount, costAmount, grossProfit, grossMargin','threshold 0.20','maxDiffPixelRatio 0.08','1600x900','1920x1080','390x844'
```

Expected: all authority, report, viewport, and threshold anchors are present before Task 5 or Task 10 begins.

## Task 2: Add Dynamic Lookup Contracts

**Files:**
- Create: `erp-server/src/main/java/com/example/erp/lookup/vo/LookupOptionVO.java`
- Create: `erp-server/src/main/java/com/example/erp/lookup/service/LookupService.java`
- Create: `erp-server/src/main/java/com/example/erp/lookup/service/impl/LookupServiceImpl.java`
- Create: `erp-server/src/main/java/com/example/erp/lookup/controller/LookupController.java`
- Create: `erp-web/src/types/lookups.ts`
- Create: `erp-web/src/api/lookups.ts`
- Modify: `erp-web/src/api/adapter.ts`
- Modify: `erp-web/src/mock/service.ts`
- Modify: `erp-web/src/mock/seed.ts`
- Test: `erp-server/src/test/java/com/example/erp/ErpApiIntegrationTest.java`
- Test: `erp-web/tests/mock-service.test.ts`

**Interfaces:**
- Produces backend `GET /api/lookups/{type}?keyword=` returning `Result<List<LookupOptionVO>>`.
- Supported types: `customers`, `suppliers`, `products`, `roles`, `departments`, `categories`, `salespeople`.
- `LookupOptionVO` fields: `value: String`, `label: String`, `meta: Map<String,Object>`.
- Frontend `loadLookup(type, keyword?) => Promise<LookupOption[]>` uses the same result in Mock and real modes.

- [ ] **Step 1: Write failing backend lookup tests**

Add assertions that disabled customer/supplier/role rows are excluded, products include `unitPrice` metadata, and `REPORT_VIEWER` appears under roles.

Run:

```powershell
cd erp-server
mvn -Dtest=ErpApiIntegrationTest#lookupEndpointsReturnEnabledAuthoritativeOptions test
```

Expected: FAIL with 404 or missing lookup symbols.

- [ ] **Step 2: Implement the typed lookup endpoint**

Use parameter-bound `JdbcTemplate` queries and a type allow-list. Return customer/supplier/product IDs as string values, role code as role value, and department/category/salesperson names as values. Protect the endpoint with `isAuthenticated()`.

- [ ] **Step 3: Write failing frontend Mock lookup tests**

Assert that the seven types exist, category values exactly match sales-row categories, and `REPORT_VIEWER` is returned.

Run:

```powershell
cd erp-web
npm test -- --run tests/mock-service.test.ts
```

Expected: new lookup assertions FAIL before Mock implementation.

- [ ] **Step 4: Implement the shared frontend lookup client**

Keep lookup fetching outside `erp-web/src/views/pageConfigs.ts`; cache stable options per session and invalidate the affected cache after customer, supplier, product, or user mutations.

- [ ] **Step 5: Verify lookup contracts**

Run both targeted commands from Steps 1 and 3. Expected: PASS with no skipped assertions.

## Task 3: Align Drawer Validation, Labels, and State-Aware Actions

**Files:**
- Modify: `erp-web/src/types/common.ts`
- Modify: `erp-web/src/views/pageConfigs.ts`
- Modify: `erp-web/src/components/common/RecordDrawer.vue`
- Modify: `erp-web/src/components/common/BusinessTablePage.vue`
- Modify: `erp-web/src/mock/service.ts`
- Test: `erp-web/tests/business-table-page.test.ts`
- Test: `erp-web/tests/mock-service.test.ts`
- Test: `erp-web/e2e/erp.spec.ts`

**Interfaces:**
- Extend `FieldConfig` with `precision`, `max`, `rules`, `lookupType`, and `displayKey`.
- Extend `BusinessPageConfig` with `editVisible(row)` and `deleteVisible(row)`.
- Keep `RowAction.visible(row)` as the workflow-action predicate.

- [ ] **Step 1: Write failing component tests**

Cover required fields plus phone pattern, positive purchase amount/production quantity, sales delivery date not before order date, production end not before start, discount 1-100, payment 0.01 to outstanding amount, and label rendering for relation fields.

Run:

```powershell
cd erp-web
npm test -- --run tests/business-table-page.test.ts
```

Expected: FAIL because `FieldConfig` and current rules support only `required` and `min`.

- [ ] **Step 2: Add typed validation and async lookup options**

Generate Element Plus rules from each `FieldConfig`; do not add domain conditionals to the template. When viewing a relation, render `displayKey` such as `customerName`, not `customerId`.

- [ ] **Step 3: Add state-aware edit/delete predicates**

Use these exact browser rules:

```text
sales: edit only PENDING_REVIEW; delete PENDING_REVIEW or CANCELLED
purchase: edit/delete only PENDING_REVIEW
production: edit/delete only PENDING
customer/supplier/user: retain backend restrictions and always defer final authority to API
```

- [ ] **Step 4: Make Mock transitions match real services**

Mock must reject the same invalid edit/delete/approve/receive/release/start/pause/complete operations with the same user-facing meaning.

- [ ] **Step 5: Verify validation and state parity**

Run:

```powershell
cd erp-web
npm test -- --run tests/business-table-page.test.ts tests/mock-service.test.ts
npx playwright test e2e/erp.spec.ts
```

Expected: PASS; invalid forms do not submit and forbidden state actions are hidden or rejected.

## Task 4: Replace Raw Entity and Map Responses With Typed VOs

**Files:**
- Create: `erp-server/src/main/java/com/example/erp/dashboard/vo/DashboardSummaryVO.java`
- Create: `erp-server/src/main/java/com/example/erp/dashboard/vo/DashboardTrendPointVO.java`
- Create: `erp-server/src/main/java/com/example/erp/dashboard/vo/DashboardTodoVO.java`
- Create: `erp-server/src/main/java/com/example/erp/reports/vo/SalesReportSummaryVO.java`
- Create: `erp-server/src/main/java/com/example/erp/reports/vo/SalesTrendPointVO.java`
- Create: `erp-server/src/main/java/com/example/erp/reports/vo/CategorySalesVO.java`
- Create: `erp-server/src/main/java/com/example/erp/reports/vo/CustomerSalesRankVO.java`
- Create: `erp-server/src/main/java/com/example/erp/reports/vo/SalesReportDetailVO.java`
- Create: `erp-server/src/main/java/com/example/erp/sales/vo/SalesOrderVO.java`
- Create: `erp-server/src/main/java/com/example/erp/system/vo/SysUserVO.java`
- Modify: corresponding service interfaces, implementations, controllers, and mapper queries
- Test: `erp-server/src/test/java/com/example/erp/ErpApiIntegrationTest.java`

**Interfaces:**
- Controllers return typed `Result<VO>`, `Result<List<VO>>`, or `Result<PageResult<VO>>`.
- `SysUserVO` must never contain `passwordHash`.
- `SalesOrderVO` contains customer label and item detail without exposing persistence-only fields.

- [ ] **Step 1: Add failing response-contract tests**

Assert OpenAPI/JSON field names for Dashboard, reports, user list/detail, and sales detail; assert `passwordHash` is absent in all user responses.

- [ ] **Step 2: Implement VOs and conversion at service boundaries**

Prefer typed SQL row mappers for Dashboard/reports and small assemblers for entity-backed modules. Do not add a generic reflection mapper.

- [ ] **Step 3: Update frontend types to consume the stable contracts**

Create domain response types where they provide compile-time value; keep `BusinessRecord` only at the generic table boundary.

- [ ] **Step 4: Verify backend and frontend compilation**

Run:

```powershell
cd erp-server
mvn -Dtest=ErpApiIntegrationTest test
cd ../erp-web
npm run build
```

Expected: PASS; no raw Dashboard/report `Map` response signatures remain.

## Task 5: Complete Dashboard and Report Contracts

**Files:**
- Modify: `erp-server/src/main/java/com/example/erp/dashboard/service/impl/DashboardServiceImpl.java`
- Modify: `erp-server/src/main/java/com/example/erp/dashboard/controller/DashboardController.java`
- Modify: `erp-server/src/main/java/com/example/erp/reports/controller/SalesReportController.java`
- Modify: `erp-server/src/main/java/com/example/erp/reports/service/impl/SalesReportServiceImpl.java`
- Modify: `erp-server/src/main/java/com/example/erp/export/ExcelExportService.java`
- Modify: `erp-web/src/api/adapter.ts`
- Modify: `erp-web/src/views/dashboard/index.vue`
- Modify: `erp-web/src/views/reports/sales.vue`
- Modify: `erp-web/src/mock/service.ts`
- Modify: `erp-web/src/mock/seed.ts`
- Test: backend integration tests, Mock tests, `erp-web/e2e/real-adapter.spec.ts`

**Interfaces:**
- `GET /api/dashboard/summary?range=1m` returns real current/previous-period change values.
- `GET /api/reports/sales/export` is a compatibility endpoint protected by `reports:sales:view` and reuses the existing workbook implementation.
- Report details expose `page`, `pageSize`, `total`, and records to the UI.

- [ ] **Step 1: Write failing Dashboard metric tests**

Seed current-month, prior-month, zero-prior, and no-current cases. Use `(current-prior)/prior*100`; define zero-prior behavior as `0` when both zero and `100` when prior is zero/current positive, and document it in the VO.

- [ ] **Step 2: Implement real Dashboard period comparisons**

Calculate each KPI from dated business data. For metrics without a historical source in the current schema, return `changeAvailable=false` and render `暂无环比` instead of a fabricated percentage; do not add a snapshot table in this closure task. A later snapshot migration must be a separately approved scope.

- [ ] **Step 3: Bind Dashboard center and range control**

The center amount must use `salesOrderAmount`. Make the selector a real `v-model`; reload trend using 6m/9m/12m options and update the accessible chart label.

- [ ] **Step 4: Write failing report contract tests**

Cover the fixed prototype KPI keys from Task 1, bar-plus-line series contract, exact export route, page 2 details, empty filters, and category parity. Also assert backend `orderCount` and `averageOrderValue` extension fields without rendering two additional KPI cards.

- [ ] **Step 5: Implement the accepted report UI and pagination**

Render the Task-1 prototype KPI order exactly. Keep `details` as `PageResult`, add Element Plus pagination, reset to page 1 on filters, and render shared EmptyState when total is zero.

- [ ] **Step 6: Add exact report export route**

Delegate to the existing export service; retain `/api/export/reports` as a compatibility route until all clients migrate.

- [ ] **Step 7: Verify Dashboard and report workflows**

Run:

```powershell
cd erp-server
mvn -Dtest=ErpApiIntegrationTest test
cd ../erp-web
npm test -- --run tests/mock-service.test.ts
npx playwright test -c playwright.real.config.ts -g 'report|routes'
```

Expected: PASS with correct filtered totals, pagination, chart canvas pixels, and workbook download.

## Task 6: Unify Blob Export With the Shared HTTP Client

**Files:**
- Modify: `erp-web/src/utils/request.ts`
- Modify: `erp-web/src/api/adapter.ts`
- Modify: `erp-web/src/components/common/BusinessTablePage.vue`
- Modify: `erp-web/src/views/reports/sales.vue`
- Test: `erp-web/tests/request.test.ts`
- Test: `erp-web/e2e/real-adapter.spec.ts`

**Interfaces:**
- Add `requestBlob(config): Promise<Blob>` using the same base URL, token, 15-second timeout, normalized error body, and 401 redirect behavior as JSON requests.
- Mock export queries all matching rows before generating a workbook-compatible file or clearly labels CSV as Mock-only in the UI/test contract.

- [ ] **Step 1: Add failing HTTP client tests**

Cover token attachment, blob response, JSON error extracted from a blob, timeout, and 401 cleanup/redirect.

- [ ] **Step 2: Implement `requestBlob` and remove raw Axios from the adapter**

Do not duplicate interceptors. Reuse shared auth/error helpers.

- [ ] **Step 3: Add export busy/disabled state**

Prevent duplicate clicks while an export is running and preserve the selected filters.

- [ ] **Step 4: Verify JSON and blob paths**

Run:

```powershell
cd erp-web
npm test -- --run tests/request.test.ts
npx playwright test -c playwright.real.config.ts -g 'downloaded workbook'
```

Expected: PASS and one network request per click.

## Task 7: Harden Status Validation, Timestamps, and Schema Evolution

**Files:**
- Modify: customer, supplier, and user request DTOs
- Create: status enum/validation classes under each owning module or `common/validation`
- Modify: `SalesOrderItem.java` and SQL schema definition
- Create: Flyway migration files under `erp-server/src/main/resources/db/migration/`
- Modify: `erp-server/pom.xml`, `erp-server/src/main/resources/application.yml`, `docker-compose.yml`, `README.md`
- Test: validation and migration integration tests

**Interfaces:**
- Allowed master-data statuses: `ACTIVE`, `DISABLED`.
- `sales_order_item` gains `created_at` and `updated_at` only through a versioned migration.
- Append-only `inventory_transaction` and `sys_audit_log` timestamp exceptions are documented rather than silently treated as mutable entities.

- [ ] **Step 1: Write failing status validation tests**

POST/PUT invalid status values and expect HTTP 400 without a database write.

- [ ] **Step 2: Add allow-list validation**

Use an enum-backed validator or typed enum accepted by Jackson; keep error messages actionable and Chinese.

- [ ] **Step 3: Prepare, but do not execute, the migration**

Add Flyway dependency/config and a migration that adds the two non-null timestamp columns with safe defaults/backfill. Document forward and rollback SQL plus affected table size query.

- [ ] **Step 4: Stop at the database execution gate**

Before applying against the persistent MySQL volume, present the exact migration, row count, backup command, rollback approach, and expected lock/impact; wait for explicit approval.

- [ ] **Step 5: Verify without changing the persistent database**

Run migration tests against a disposable test database/container only. Expected: clean schema reaches latest version and existing rows receive valid timestamps.

## Task 8: Make Audit Records Object-Level and Failure-Aware

**Files:**
- Create: `erp-server/src/main/java/com/example/erp/audit/AuditAction.java`
- Create: `erp-server/src/main/java/com/example/erp/audit/AuditTargetResolver.java`
- Modify: `erp-server/src/main/java/com/example/erp/audit/AuditLogFilter.java`
- Test: `erp-server/src/test/java/com/example/erp/ErpApiIntegrationTest.java`

**Interfaces:**
- Stable actions include `sales.create`, `sales.update`, `sales.delete`, `sales.approve`, `sales.ship`, `purchase.receive`, `inventory.stock_in`, `inventory.stock_out`, `finance.receive`, `user.role_change`, `user.password_reset`.
- Resolve a numeric path ID into `target_id`; creation may obtain target ID from a request attribute set by the service/controller.
- Never persist passwords, Authorization headers, tokens, or raw sensitive request bodies.

- [ ] **Step 1: Write failing audit tests**

Cover a successful update with target ID, validation failure, forbidden operation, and failed login; assert secrets are absent.

- [ ] **Step 2: Refactor filter execution into try/finally**

Capture status and exception outcome without swallowing the original exception. Keep audit persistence failure non-blocking but logged.

- [ ] **Step 3: Add stable action and target resolution**

Use an explicit route table, not substring guesses. Unknown write routes fall back to `http.<method>` while preserving URI/module.

- [ ] **Step 4: Verify audit semantics**

Run:

```powershell
cd erp-server
mvn -Dtest=ErpApiIntegrationTest#*audit* test
```

Expected: PASS; target IDs and stable actions are populated where applicable, failures are recorded, and secrets are absent.

## Task 9: Add Missing Real-API Browser Workflows

**Files:**
- Modify: `erp-web/e2e/real-adapter.spec.ts`
- Modify: `erp-web/playwright.real.config.ts` if isolation needs dedicated fixtures
- Modify: backend test seed SQL only when deterministic records are required

**Interfaces:**
- Each workflow creates or changes one uniquely named record, reloads the page, and verifies persistence.
- Tests run against the disposable H2-backed real API profile, not the developer's persistent MySQL volume.

- [ ] **Step 1: Add purchase approve/receive workflow**

Create an order, approve it, receive it, reload, and assert final state. Include invalid second receive.

- [ ] **Step 2: Add stock in/out workflow**

Record initial quantity, stock in, stock out, reload, verify exact result, and verify over-withdrawal error.

- [ ] **Step 3: Add production workflow**

Create, release, start, pause, resume, complete, reload, and verify state-aware controls.

- [ ] **Step 4: Add receivable payment workflow**

Pay `0.01`, reload exact balances, then test overpayment rejection.

- [ ] **Step 5: Add customer and supplier workflows**

Create, edit, disable, enable, reload, and verify referenced-record deletion conflict where applicable.

- [ ] **Step 6: Add user role/status/password workflow**

Create a `REPORT_VIEWER`, verify route access, disable and verify existing token revocation, reset password, and verify login behavior.

- [ ] **Step 7: Run the complete real adapter suite**

Run:

```powershell
cd erp-web
npm run test:e2e:real
```

Expected: all workflows pass with no browser console/page errors.

## Task 10: Establish Ten-Page Visual Acceptance

**Files:**
- Create: `docs/audits/visual-baseline-manifest.json`
- Create: ten prototype crop PNGs under `erp-web/e2e/baselines/reference/`
- Modify: `erp-web/e2e/visual-matrix.spec.ts`
- Modify: `erp-web/e2e/compose-smoke.spec.ts`
- Add generated screenshots only under the repository's existing artifact policy

**Interfaces:**
- Manifest fields: route, prototype crop path, viewport, maxPixelDiffRatio, required landmarks, allowed dynamic masks.
- Required viewports for every route: 1600x900, 1920x1080, 390x844.
- Pixel threshold is fixed by Task 1 at `threshold: 0.20` and `maxDiffPixelRatio: 0.08`; do not loosen it after seeing failures.

- [ ] **Step 1: Create and manually verify prototype crops**

Crop the overview into ten page references. Record source image dimensions and crop rectangles in the manifest. Inspect each crop before use.

- [ ] **Step 2: Add 1920 coverage for all ten pages**

Retain current clipping, canvas-pixel, console, and page-error checks at every viewport.

- [ ] **Step 3: Add reference comparisons**

Normalize only approved dynamic areas. Do not mask layout, headings, menus, cards, filters, columns, or chart geometry.

- [ ] **Step 4: Run Mock visual matrix**

Run:

```powershell
cd erp-web
npm run test:e2e -- e2e/visual-matrix.spec.ts
```

Expected: ten routes pass all three viewports and the approved visual threshold.

- [ ] **Step 5: Run Compose visual smoke**

Start existing services without rebuild if current images match the source being assessed; otherwise obtain approval for `docker compose up --build`. Then run:

```powershell
npm run test:e2e:compose
```

Expected: real MySQL/Redis/API pages pass the same structural checks with nonblank charts and no clipping.

## Task 11: Full Verification, Audit Refresh, and Delivery Gate

**Files:**
- Modify: `README.md`
- Modify: `docs/audits/2026-08-14-plan-compliance-audit.md`
- Modify: this plan's checkboxes as work is completed

**Interfaces:**
- Produces a final evidence table with command, date, exit code, test count, and known skips.
- Does not claim completion while any mandatory row remains Partial.

- [ ] **Step 1: Run backend verification**

```powershell
cd erp-server
mvn test
```

Expected: exit 0, zero failures/errors. If optional MySQL regression tests require external variables, report them separately rather than silently skipping.

- [ ] **Step 2: Run frontend unit and build verification**

```powershell
cd erp-web
npm test
npm run build
```

Expected: both exit 0.

- [ ] **Step 3: Run all E2E layers**

Run these commands sequentially; do not launch the three Playwright stacks concurrently because independent browser/server workloads have already caused timeout-only false negatives on this machine.

```powershell
npm run test:e2e
npm run test:e2e:real
npm run test:e2e:compose
```

Expected: all configured tests pass; screenshots are inspected at the three required viewports.

- [ ] **Step 4: Verify running services and database state**

```powershell
cd ..
docker compose ps
Invoke-RestMethod http://127.0.0.1:8080/actuator/health
docker compose exec -T redis redis-cli ping
```

Expected: four services running, MySQL/Redis/backend healthy, health `UP`, Redis `PONG`.

- [ ] **Step 5: Re-run the 42-chapter audit**

For every row in `docs/audits/2026-08-14-plan-compliance-audit.md`, replace status only when current code and fresh evidence support it. Keep reasonable deviations and product-decision exclusions explicit.

- [ ] **Step 6: Scan plans and source for placeholders and accidental secrets**

```powershell
$placeholderPattern = ('TB' + 'D|此处' + '省略|自行' + '实现|Lorem ' + 'Ipsum')
Get-ChildItem -Recurse -File docs,erp-web/src,erp-server/src | Select-String -Pattern $placeholderPattern
Get-ChildItem -Recurse -File . -Exclude package-lock.json | Select-String -Pattern 'BEGIN PRIVATE KEY|Bearer\s+[A-Za-z0-9_-]{20,}|password\s*[:=]\s*[^$\{]'
```

Expected: no unresolved implementation placeholders and no committed secrets; documented local development defaults are reviewed and explicitly exempted.

- [ ] **Step 7: Perform workspace review without Git assumptions**

If the root remains outside Git, record file timestamps and a sorted changed-file manifest. If it becomes a Git repository, additionally run `git diff --check`, inspect `git diff`, and run `git status --short`.

- [ ] **Step 8: Update README with current truth**

Document dynamic lookups, report KPI decision, exact export compatibility route, migration execution gate, visual commands, and any remaining unverified item. Do not describe a suggested future capability as implemented.

## Completion Criteria

The gap-closure work is complete only when:

1. Every mandatory audit row is `Complete` or has an explicitly approved product-level deviation.
2. No P1 item remains open.
3. Fresh backend, frontend, build, Mock E2E, real E2E, and Compose evidence is recorded.
4. Ten pages pass 1600x900, 1920x1080, and 390x844 structural checks and the pre-approved visual threshold.
5. No database migration has been applied without a separate explicit confirmation.
6. The final delivery distinguishes verified facts, unverified items, reasonable deviations, and remaining risks.
