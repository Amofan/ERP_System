# ERP Plan Compliance Audit

**Audit date:** 2026-08-14  
**Baseline:** `ERP后台管理系统_完整代码生成提示词与架构.md` (2,191 lines, 42 top-level chapters)  
**Prototype:** `b5435616-2a4b-4d72-bb79-d9b259e699c7.png` (1,536 x 1,024 overview containing the ten reference pages)  
**Scope:** frontend, backend, SQL, Docker Compose, README, unit/integration/E2E tests, and available visual artifacts.

## Audit Method

- Requirements containing `必须`, `严格`, `所有`, or a final acceptance checkbox are treated as mandatory.
- Text marked `推荐`, `建议`, `示例`, or `可显示` is not counted as a mandatory failure unless a later mandatory section adopts it.
- `完成` means current code or this audit's runtime evidence supports the requirement.
- `部分完成` means the main capability exists but one or more explicit details, contracts, states, or verification conditions are missing.
- `合理偏离` means an equivalent implementation exists but the repository structure or suggested route differs.
- Test success alone is not proof of requirement compliance. Visual similarity is not called 1:1 without an image baseline and repeatable comparison threshold.

## Executive Conclusion

The repository is a runnable full-stack ERP, not a static prototype. The ten routes, real ECharts, Mock/real adapter, Spring Boot API, MySQL, Redis, JWT/RBAC, Excel export, audit persistence, Docker Compose, and major business workflows exist. It must nevertheless **not** be described as line-by-line complete or proven 1:1.

Chapter-level result:

| Status | Chapters | Count |
|---|---|---:|
| Complete | 1, 2, 3, 8, 9, 11, 13, 14, 17, 18, 20, 21, 26, 27, 32, 33, 41 | 17 |
| Partially complete | 5, 6, 7, 10, 12, 15, 16, 19, 22, 23, 24, 25, 28, 29, 30, 34, 35, 36, 38, 39, 40, 42 | 22 |
| Reasonable structural deviation | 4, 37 | 2 |
| Recommended item not adopted | 31 | 1 |

There is no P0 blocker. The highest priority gaps are data correctness, report contract/pagination, dynamic lookup data, frontend validation/state parity, Dashboard real metrics, and the missing response VO boundary.

## Runtime Evidence From This Audit

The following evidence was collected on 2026-08-14, after starting the **existing** Compose containers without rebuilding images, removing volumes, or executing migrations:

- `docker compose ps`: MySQL, Redis, and backend were `healthy`; frontend was running.
- `GET http://127.0.0.1:8080/actuator/health`: `UP`.
- `GET /v3/api-docs`: HTTP 200; frontend root: HTTP 200.
- `redis-cli ping`: `PONG`.
- MySQL schema: 16 tables; 7 roles; 35 permissions.
- 30 consecutive `POST /api/auth/login` requests returned HTTP 200.
- `sys_audit_log` increased from 14 to 44 rows, proving write-path persistence.
- All 44 audit rows had `target_id IS NULL`, proving the current audit trail lacks object-level traceability.

These checks verify service connectivity and selected paths. They do not replace the full test suite or prove every acceptance item.

Fresh verification completed later in the same audit:

- `mvn test`: build success; 36 discovered, 33 executed and passed, 3 MySQL-only regression tests skipped because that command did not set `MYSQL_TEST_URL`.
- `mvn -Dtest=AtomicUpdateMySqlRegressionTest test` with the running local Compose MySQL: 3/3 passed; every test used an explicit transaction rollback.
- `npm test`: 2 files, 9/9 tests passed.
- `npm run build`: success; Rollup reported large Element Plus/ECharts chunks but no compile error.
- `npm run test:e2e`: 7/7 passed when run alone. An earlier attempt that launched Mock, real-adapter, and Compose E2E concurrently produced two Mock timeouts; isolated rerun passed, so final verification must keep these suites sequential.
- `npm run test:e2e:real`: 4/4 passed against the H2-backed real API test profile.
- `npm run test:e2e:compose`: 1/1 passed against the running MySQL/Redis/backend/frontend Compose stack.

## Chapter-by-Chapter Traceability

| Ch. / baseline lines | Level | Status | Current evidence | Exact gap or deviation |
|---|---|---|---|---|
| 1 / 18-48 Product definition | Mandatory | Complete | `erp-web/src`, `erp-server/src`, `sql`; shared components and API adapter | The intended runnable full-stack product exists. Remaining cross-cutting details are recorded below. |
| 2 / 51-79 Ten pages and menu | Mandatory | Complete | `erp-web/src/router/index.ts:6`; `AppSidebar.vue:15-25` | Ten routes and menu order exist. |
| 3 / 83-133 Global UI | Mandatory | Complete | `assets/styles/index.css:1-25`; `stores/app.ts:4-12` | 208 px sidebar, 64 px header, palette, spacing, radii, typography, and non-emoji icons match the specification. |
| 4 / 137-212 Frontend directory | Recommended structure; strict API/type wording later | Reasonable deviation | `api/adapter.ts`; `types/common.ts`; `components/common/BusinessTablePage.vue` | Uses a generic adapter, config-driven pages, and shared types instead of per-domain API/type files. Behavior is equivalent, but the exact directory is not reproduced. |
| 5 / 216-261 Header and Sidebar | Mandatory | Partial | `AppHeader.vue:47-83`; `AppSidebar.vue:32-58` | Required controls exist. Global search and profile are message-only placeholders; notifications are static; collapsed icon control lacks a stable accessible name. |
| 6 / 265-330 Dashboard | Mandatory | Partial | `dashboard/index.vue:50-110`; `api/adapter.ts:54-66`; `DashboardServiceImpl.java:19-59` | Six blocks and APIs exist, with Skeleton/Error. Six MoM values are hard-coded; doughnut center is hard-coded; the visible 9m selector is not interactive and differs from the 6m baseline example. |
| 7 / 335-431 Sales | Mandatory | Partial | `pageConfigs.ts:10-24`; `RecordDrawer.vue:23-50`; sales controller/service | CRUD, approve, ship, item rows, and amount calculation exist. Customer/product lookups are hard-coded to five values; view mode exposes IDs; frontend lacks delivery-after-order validation; action visibility and Mock state rules do not mirror backend restrictions. |
| 8 / 435-488 Purchase | Mandatory | Complete | `pageConfigs.ts:27-41`; purchase controller/service | Required filters, columns, CRUD, approve, receive, and export capability exist. Dynamic lookup and stronger validation are quality gaps, not explicit chapter-8 omissions. |
| 9 / 492-565 Inventory | Mandatory | Complete | `pageConfigs.ts:44-54`; inventory controller/mapper/service | Required fields, server-derived three-state stock status, alerts, stock-in, and stock-out exist. |
| 10 / 569-630 Production | Mandatory | Partial | `pageConfigs.ts:57-68`; production controller/service | CRUD, release, start, pause, complete exist. `RELEASED` is reachable but absent from the filter; zero quantity and reversed plan dates are not blocked in the browser. Cancelled is display/filter-only and has no transition; the chapter does not mandate a cancel API. |
| 11 / 635-700 Receivables | Mandatory | Complete | `finance/receivables.vue`; `pageConfigs.ts:71-80`; receivable mapper/service | Statistics, list, details, payment, states, and atomic overpayment protection exist. Browser amount control incorrectly disallows 0.01-0.99, recorded as validation parity work. |
| 12 / 704-763 Sales report | Mandatory | Partial | `reports/sales.vue:67-80`; `api/adapter.ts:68-78`; report controller/service | Four charts, filters, details, and export capability exist. Exact `/api/reports/sales/export` is absent; detail UI requests only page 1/100 with no pagination or empty state. The prototype is authoritative for visible KPI labels and chart composition: sales total, cost, gross profit, gross margin, with sales bars plus cost line. `orderCount` and `averageOrderValue` remain valid backend extension fields. |
| 13 / 768-821 Customers | Mandatory | Complete | `pageConfigs.ts:83-92`; customer controller/service | CRUD, enable/disable, search, pagination, and export exist. |
| 14 / 826-879 Suppliers | Mandatory | Complete | `pageConfigs.ts:88-92`; supplier controller/service | CRUD, enable/disable, search, pagination, and export exist. |
| 15 / 884-943 Users | Mandatory | Partial | `pageConfigs.ts:95-101`; `SysUserController.java`; `SysUserServiceImpl.java:32-44` | CRUD, status, reset password, and role-based authorization exist. UI role lookup is hard-coded and omits `REPORT_VIEWER`; assignment supports one role only. Single-role assignment is acceptable for the prototype, but lookup drift makes authorization incomplete in practice. |
| 16 / 948-1007 Backend structure | Mandatory | Partial | Domain controller/service/impl/mapper/entity/request DTO packages | Persistent modules have the expected layers, but response VO classes are absent and controllers return entities or raw maps. This conflicts with the strict no-omitted-VO wording. |
| 17 / 1008-1038 Unified response | Mandatory | Complete | `common/Result.java` | JSON APIs use `code/message/data`; binary Excel is a reasonable exception. |
| 18 / 1039-1057 Unified pagination | Mandatory | Complete | `PageQuery.java:9-32`; `PageResult.java`; MyBatis-Plus config | Business lists use bounded page/pageSize and server pagination. Report detail is paginated server-side but not exposed correctly by the frontend. |
| 19 / 1058-1204 Database design | Mandatory | Partial | `sql/schema.sql:6-49`; eight core entities extend `BaseEntity` | Required core tables/fields exist. Strict “all entities have createdAt/updatedAt” is not met by `SalesOrderItem`; append-only transaction/audit records have only createdAt. No migration/versioning mechanism exists for persistent-volume upgrades. |
| 20 / 1205-1261 RBAC | Mandatory | Complete | `permission.sql:4-21`; security annotations; `AppSidebar.vue:17-25` | User-Role-Permission, suggested roles, permissions, backend enforcement, and frontend visibility exist. |
| 21 / 1262-1306 Login/JWT | Mandatory | Complete | auth controller/service; JWT filter/provider; user details service | Login, expiry, user data, BCrypt, per-request user/permission refresh, and initial-password change are implemented. |
| 22 / 1307-1340 Axios | Mandatory | Partial | `utils/request.ts`; `api/adapter.ts:74-78` | Normal JSON calls use common timeout, token, unwrap, and 401 handling. Blob export creates a separate Axios call and bypasses the shared timeout/error/401 path. |
| 23 / 1341-1377 Unified pages | Mandatory result, suggested component split | Partial | `BusinessTablePage.vue:116-171`; `RecordDrawer.vue` | Equivalent shared page/table/form structure exists. Domain field validation is mostly `required`; loading/disabled behavior is incomplete for concurrent actions and export. |
| 24 / 1378-1405 Table actions | Mandatory | Partial | `BusinessTablePage.vue:27-101` | View/edit/delete links and delete confirmation exist. Edit/delete visibility is not state-aware, so invalid actions remain visible until the real API rejects them; Mock does not consistently reject them. |
| 25 / 1406-1430 Mock | Mandatory | Partial | `mock/seed.ts`; `mock/service.ts` | Rich business data, filtering, pagination, CRUD, and workflows exist. Report category UI uses `电子产品/机械设备`, while Mock rows use `电子元器件/机械零件`, so those filters produce false empty results. Mock export only serializes the loaded page as CSV. |
| 26 / 1431-1459 API sample shape | Example adopted | Complete | `types/common.ts:1-12`; `utils/request.ts` | Response and page shapes match. |
| 27 / 1460-1508 Routes | Mandatory | Complete | `router/index.ts` | Ten routes, login, metadata, and permission guard exist. |
| 28 / 1509-1625 Main generation prompt | Mandatory aggregate | Partial | Whole repository | Main stack and product are implemented, but strict directory/type/VO, validation, real-data, and visual-proof constraints remain open. |
| 29 / 1626-1726 Per-page prompts | Mandatory aggregate | Partial | Ten view modules and shared page config | Ten pages exist; the page-specific deviations in chapters 6-15 remain. |
| 30 / 1727-1790 Service design | Recommended, adopted | Partial | Ten service interfaces/implementations | Named services exist. Dashboard/report services return raw maps rather than typed DTO/VO contracts. |
| 31 / 1791-1836 Inferred business links | Recommended inference | Recommended item not adopted | Order actions currently update state only | Sales-to-receivable, purchase-to-inventory, and production-to-inventory automatic links are not implemented. They must not be added without confirmed business rules because the baseline labels them as inferred. |
| 32 / 1837-1862 Inventory transaction | Recommended, adopted | Complete | `schema.sql:45-46`; inventory transaction entity/mapper/service | In/out transactions and real operator IDs are persisted. |
| 33 / 1863-1896 Role-permission tables | Recommended, adopted | Complete | `schema.sql:12-19`; `permission.sql` | Complete RBAC tables and seed assignments exist. |
| 34 / 1897-1932 Audit log | Recommended plus final acceptance | Partial | `AuditLogFilter.java:21-38`; live `sys_audit_log` query | Non-read API calls persist user/module/method/URI/IP/status. `target_id` is always null; actions are raw HTTP strings; failures thrown before `chain.doFilter` returns may not be logged; sensitive-field redaction is not a structured policy. |
| 35 / 1933-1955 Excel export | Mandatory pages; suggested route | Partial | export controller/service; Apache POI dependency | Eight modules export XLSX through `/api/export/{module}`. Capability is present, but report chapter's exact route is absent and Mock export is current-page CSV rather than filtered full export. |
| 36 / 1956-1982 Global errors | Mandatory | Partial | `GlobalExceptionHandler.java:19-78` | Validation, business, database conflict, auth, and fallback handlers exist. Frontend domain validation/status white lists remain weak; this chapter's backend handler itself is complete. |
| 37 / 1983-2020 Docker Compose | Recommended | Reasonable deviation | `docker-compose.yml` | Four services, health dependencies, persistent volumes, loopback binding, and env variables improve on the sample. No Flyway/Liquibase upgrade path exists. |
| 38 / 2021-2051 README | Mandatory | Partial | `README.md:1-123` | Required subjects are covered, including database and Redis startup through Compose. README states `npm run test:e2e:real` is independent of local MySQL/Redis, but an optional MySQL regression test still depends on an external DB environment when explicitly selected; migration/upgrade limitations are not described. |
| 39 / 2052-2106 Final acceptance | Mandatory | Partial | test sources and visual artifacts; this audit's service checks | Core routes and workflows have tests. Only Dashboard has a 1920 screenshot; other pages lack 1920 coverage and all pages lack prototype baseline diff/tolerance. Seven business areas lack full real-API browser workflow coverage. User authorization is role assignment only. |
| 40 / 2108-2135 Final hard constraints | Mandatory | Partial | repository scan and architecture | No TODO/Lorem/emoji/static chart images; real APIs and modular layers exist. Hard-coded lookup data, Dashboard center/MoM values, missing VOs, and Mock/real divergence violate the real-data/extensibility intent. |
| 41 / 2136-2161 Final project form | Recommended | Complete | root structure | `erp-web`, `erp-server`, `sql`, Compose, and README exist. |
| 42 / 2162-2191 End-to-end closure | Mandatory conclusion | Partial | running Compose stack and major workflow tests | Vue -> API -> MySQL/Redis -> JWT/RBAC is operational, but exact plan conformance and proven 1:1 visual acceptance are not closed. |

## Priority Gap Register

### P1 - Required Before Claiming Plan Completion

| ID | Gap | Evidence | Acceptance target |
|---|---|---|---|
| P1-01 | Dashboard MoM, doughnut center, and range are not real/controlled | `DashboardServiceImpl.java:28`; `dashboard/index.vue:77-82` | Current/previous-period metrics are calculated; center equals summary value; range selection reloads data. |
| P1-02 | Dynamic customer/supplier/product/role/department/category/salesperson lookups are absent | `pageConfigs.ts:20,37,99`; `RecordDrawer.vue:24-27` | Newly created enabled master data appears without a frontend rebuild; `REPORT_VIEWER` is assignable. |
| P1-03 | Report contract and UI are incomplete | `reports/sales.vue:47-80`; `adapter.ts:71-72` | Exact export route exists; visible KPI labels remain the prototype set; trend remains the prototype bar-plus-line composition; detail pagination and empty state work. |
| P1-04 | Mock report category filter is wrong | `mock/seed.ts:23-31`; `mock/service.ts:154-162`; `reports/sales.vue:72` | Every visible category filter returns the same category in Mock and real mode. |
| P1-05 | Frontend validation and state rules do not match backend | `RecordDrawer.vue:30,47-50`; `BusinessTablePage.vue:27-33` | Positive/decimal/date/phone rules and state-aware actions block invalid requests before submission; Mock rejects the same transitions. |
| P1-06 | Report detail pagination silently caps at 100 groups | `adapter.ts:71`; `reports/sales.vue:80` | Page, pageSize, total, page changes, filtered reload, and export are covered. |
| P1-07 | Response VO layer is omitted | controllers and services return Entity/Map | Typed response DTO/VOs exist for user, Dashboard, report, sales detail, and page records; password/internal columns cannot leak. |
| P1-08 | High-value workflows lack real browser closure | existing E2E focuses routes, sales, reports, and RBAC | Purchase, stock, production, payment, customer, supplier, and user workflows persist and reload under real APIs. |
| P1-09 | Visual 1:1 claim has no repeatable proof | prototype overview plus screenshots only | Ten pages have 1600, 1920, and 390 evidence; reference crops and agreed screenshot thresholds exist; no clipping/console errors. |

### P2 - Quality and Contract Hardening

- Add stable business action codes and target IDs to audit records; cover success, validation failure, forbidden, and authentication failure without logging secrets.
- Add status allow-list validation for customer, supplier, and user; document append-only timestamp exceptions.
- Route export through the shared HTTP client; include timeout, normalized errors, 401 handling, loading, and double-submit protection.
- Replace free-text prototype dictionaries with selects where required; expose labels in view mode rather than foreign-key IDs.
- Add report Empty and receivable-statistics Loading states; add accessible names to icon-only controls.
- Add a migration/versioning mechanism before the next persistent-volume schema change.
- Add ESLint and Prettier only if the team elects to adopt the recommended toolchain; their absence is not a current mandatory functional failure.

### P3 - Requires Product Decision

- Confirm whether users may hold multiple roles and whether role/permission administration pages are in scope.
- Confirm automatic sales/receivable, purchase/inventory, and production/inventory links before implementing chapter 31.

The report conflict is already resolved by the project's prototype-first requirement: the visible report uses the prototype KPI set and bar-plus-line trend. The backend may expose order count and average order value without adding non-prototype visual modules.

## Verification Gaps and Residual Risk

- The current suites pass as recorded above, but their coverage does not prove the open requirements in the P1 register.
- Starting existing containers validates the current images, not necessarily the unbuilt working-tree source.
- The root directory is not a Git repository, so `git status`, `git diff`, and `git diff --check` cannot be used. File-level checks replace Git review for this audit.
- The prototype is a single overview image rather than ten separate ground-truth images. Crop coordinates and visual tolerances must be recorded before any 1:1 claim.

The executable remediation sequence is maintained in `docs/superpowers/plans/2026-08-14-erp-plan-gap-closure.md`.
