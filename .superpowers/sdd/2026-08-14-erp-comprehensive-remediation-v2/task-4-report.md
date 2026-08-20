# Task 4 Report: Dynamic Lookup API

## Status

DONE_WITH_CONCERNS

## Completed Scope

- Added authenticated lookup endpoints for customers, suppliers, products, roles, departments, categories, and salespersons under `/api/lookups`.
- Applied the exact endpoint permission matrix from the Task 4 brief with explicit method-level `@PreAuthorize` expressions.
- Implemented all lookup reads with `JdbcTemplate` positional parameters. User-provided keywords are never concatenated into SQL.
- Capped every result set at 100 and ordered exact code/name matches first, followed by stable code/name ordering. Categories are deduplicated, trimmed, empty values are excluded, and values are sorted.
- Limited customer, supplier, role, and salesperson options to `ACTIVE` rows. Product options expose SKU, name, `unitCost`, available quantity, category, and a disabled flag derived from no available stock.
- Added `ActiveStatus` and changed `SysUserRequest` to use `departmentId`, `roleId`, and the typed optional status.
- Changed user writes to validate the department by ID and validate that the requested role exists and is `ACTIVE`; transactional rollback keeps failed creates from persisting a user.
- Added `customerId` and `salespersonId` to `PageQuery`. Sales reports prioritize those exact IDs and retain the existing customer/salesperson name filters for legacy clients.
- Updated the existing backend user CRUD integration payload to the intentional ID-based request contract.

## Files Changed

- Created `erp-server/src/main/java/com/example/erp/common/validation/ActiveStatus.java`.
- Created `erp-server/src/main/java/com/example/erp/lookup/controller/LookupController.java`.
- Created `erp-server/src/main/java/com/example/erp/lookup/service/LookupService.java`.
- Created `erp-server/src/main/java/com/example/erp/lookup/service/impl/LookupServiceImpl.java`.
- Created `erp-server/src/main/java/com/example/erp/lookup/vo/ProductLookupVO.java`.
- Added `erp-server/src/test/java/com/example/erp/lookup/LookupControllerIntegrationTest.java` as the Task 4 contract/integration suite.
- Modified `erp-server/src/main/java/com/example/erp/common/PageQuery.java`.
- Modified `erp-server/src/main/java/com/example/erp/system/dto/SysUserRequest.java`.
- Modified `erp-server/src/main/java/com/example/erp/system/service/impl/SysUserServiceImpl.java`.
- Modified `erp-server/src/main/java/com/example/erp/reports/service/impl/SalesReportServiceImpl.java`.
- Modified `erp-server/src/test/java/com/example/erp/ErpApiIntegrationTest.java` for the new user request contract.

## TDD Evidence

RED command from `E:\erp-houtai-management-system\erp-server`:

```powershell
mvn -Dtest=LookupControllerIntegrationTest test
```

RED result on August 14, 2026: exit code `1`; `Tests run: 5, Failures: 5, Errors: 0, Skipped: 0`. The failures showed the seven lookup routes were absent, user writes still expected department/role text, and report ID filters were not applied.

Final GREEN command:

```powershell
mvn -q -Dtest=LookupControllerIntegrationTest test
```

Final GREEN result: exit code `0`; `Tests run: 5, Failures: 0, Errors: 0, Skipped: 0`, elapsed 15.38 seconds.

The integration suite verifies:

- dynamic active and disabled master-data behavior;
- product cost, available-stock, category, and disabled projections;
- `REPORT_VIEWER` role availability;
- exact-match ordering, the 100-row cap, and a SQL-injection-shaped keyword;
- anonymous 401 behavior plus sales, purchase, report, and system-user permission separation;
- ID-based department/role writes and rollback on invalid IDs/inactive roles;
- report ID filters taking priority while legacy name filters remain supported.

## Regression Verification

```powershell
mvn -q test
```

Result: exit code `0`; 7 test suites reported `Tests run: 51, Failures: 0, Errors: 0, Skipped: 3`.

Targeted source scans returned no matches for:

- old `department()` / `role()` request accessors or old JSON request fields in backend tests;
- Java concatenation of `keyword` or normalized `term` into Lookup SQL;
- persistence-entity or raw-`Map` response types in `LookupController`.

Direct inspection confirmed all seven controller methods have the permission expressions specified in the brief, every lookup SQL statement uses bound placeholders for keyword values, and every statement contains the fixed `LIMIT 100` cap.

## Self-Review

- Confirmed lookup option numeric values are database IDs while category values remain strings.
- Confirmed `unitCost` is exposed only as a product fact and is not introduced as a sales-price field or used to populate sales order pricing.
- Confirmed Task 3's set-based, deterministic active-role and permission projections are unchanged; only create/update role assignment now resolves an active role by ID.
- Confirmed report filtering selects either an ID predicate or its legacy name predicate, never both for the same dimension, so an ID takes priority exactly as required.
- Confirmed no schema, migration, Docker, deployment, credential, remote Git, persistent MySQL, or persistent Redis operation occurred.
- The repository root is not a Git work tree, so `git diff`, `git diff --check`, and `git status` are unavailable. Review used the complete changed-file list, direct source inspection, targeted scans, and fresh test evidence.

## Concerns and Unverified Items

- The 3 skipped tests are the existing environment-gated external-MySQL atomic update regression tests. They were not enabled because Task 4 explicitly prohibits touching external persistent state.
- Lookup SQL was exercised against the repository's isolated H2 database in MySQL compatibility mode, not against the persistent MySQL service.
- Maven still prints the existing Mockito/Byte Buddy dynamic-agent warning on the current JDK; it does not fail the tests and was not introduced by this task.
- Frontend consumers still use their existing static/legacy fields until Task 5 connects them to these endpoints; that work is outside Task 4.

## Fix Round 1: Reviewer Findings

### Status

COMPLETED_WITH_EXISTING_ENVIRONMENT_CONCERNS

### Fixes

- Unified category normalization between Lookup and sales reports. Sales-report category predicates now use `TRIM(i.category) = ?`, and category aggregation projects and groups by `TRIM(i.category)` so padded and unpadded stored values are filtered and displayed as one category.
- Preserved an existing user's status when an update omits optional `status`. Creation still defaults a missing status to `ACTIVE`; update only changes status when the request explicitly supplies it.
- Strengthened the dynamic role fixture. The active `REPORT_VIEWER` asserted by the Lookup test is recreated inside a test transaction after deleting its isolated seed relationships in foreign-key order, and its new ID is asserted.
- Added update-path integration coverage for department and role changes, omitted status, inactive roles, invalid departments, and transaction rollback/no partial mutation of user or role state.

### TDD Evidence

RED command from `E:\erp-houtai-management-system\erp-server`:

```powershell
mvn -Dtest=LookupControllerIntegrationTest test
```

RED result: exit code `1`; `Tests run: 9, Failures: 2, Errors: 0, Skipped: 0`.

- The padded-category regression expected sales amount `150` but received `50`, proving that the original raw equality predicate omitted the padded stored row.
- The omitted-status update expected `DISABLED` but received `ACTIVE`, proving that the shared create/update default reactivated the user.
- The remaining seven tests passed, including dynamic `REPORT_VIEWER` creation and both failed-update rollback checks.

Final targeted GREEN command:

```powershell
mvn -q -Dtest=LookupControllerIntegrationTest test
```

Final targeted GREEN result: exit code `0`; Surefire reported `Tests run: 9, Failures: 0, Errors: 0, Skipped: 0`.

The first post-implementation rerun exposed a test-only field-name mistake (`salesAmount` instead of the established `CategorySalesVO.value` JSON property). Correcting that assertion did not require another production change; the final targeted run above is the authoritative GREEN result.

Evidence logs:

- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-4-fix-round-1-red.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-4-fix-round-1-green.log`

### Regression Verification

```powershell
cd E:\erp-houtai-management-system\erp-server
mvn -q test
```

Result: exit code `0`; 7 Surefire suites reported `Tests run: 55, Failures: 0, Errors: 0, Skipped: 3`.

```powershell
cd E:\erp-houtai-management-system\erp-web
npx vue-tsc -b --pretty false
```

Result: exit code `0`; no diagnostics.

Targeted source scans confirmed the sales-report filter, grouping, and display projection all use `TRIM(i.category)`, and found no old raw category equality/grouping expression in that service.

### Fix-Round Files Changed

- `erp-server/src/main/java/com/example/erp/reports/service/impl/SalesReportServiceImpl.java`
- `erp-server/src/main/java/com/example/erp/system/service/impl/SysUserServiceImpl.java`
- `erp-server/src/test/java/com/example/erp/lookup/LookupControllerIntegrationTest.java`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-4-fix-round-1-red.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-4-fix-round-1-green.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-4-report.md`

### Safety and Remaining Concerns

- All database mutations occurred only in the repository's isolated H2 integration-test database initialized before each test method.
- No persistent MySQL/Redis access, Docker action, migration, DDL, deployment, credential change, or remote-state operation was performed.
- The same existing limitations remain: persistent-MySQL compatibility was not exercised, three external-MySQL-gated tests remain skipped, and Maven prints the pre-existing Mockito/Byte Buddy dynamic-agent warning.
- The repository root remains outside Git, so change review used the scoped file list, SHA-256 manifests, source scans, and fresh test evidence instead of `git diff`, `git diff --check`, or `git status`.
