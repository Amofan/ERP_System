# Task 3 Report: Business Controller Entity Responses to VO

## Status

DONE_WITH_CONCERNS

## Completed Scope

- Replaced persistence-entity response types in the sales, purchase, inventory, production, receivable, customer, supplier, and system-user Controller/Service boundaries with immutable Java record VOs.
- Added one explicit assembler per domain. Controllers never receive persistence entities, and assemblers use direct field mapping rather than reflection or `ObjectMapper.convertValue`.
- Added the sales-order-item projection query joining `sales_order_item` to `inventory_item`, so sales details expose both identifiers and display labels (`itemId`, `sku`, and `productName`).
- Preserved existing state transitions, authorization annotations, endpoint URLs, transaction annotations, validation, and persistence schemas.
- Changed receivable statistics from a raw `Map<String, BigDecimal>` response to `ReceivableStatisticsVO`.
- Changed system-user responses to `SysUserVO`; the VO has no `passwordHash` component and includes department/role identifiers and labels, roles, and permissions.
- Updated Excel export page collection to consume the typed VO service methods through a generic typed page collector while preserving the existing workbook columns.
- Added matching TypeScript domain contracts in `erp-web/src/types/domain.ts`.

## Complete Change List

### Sales

- Created `erp-server/src/main/java/com/example/erp/sales/vo/SalesOrderItemVO.java`.
- Created `erp-server/src/main/java/com/example/erp/sales/vo/SalesOrderVO.java`.
- Created `erp-server/src/main/java/com/example/erp/sales/vo/SalesOrderVOAssembler.java`.
- Modified `erp-server/src/main/java/com/example/erp/sales/controller/SalesOrderController.java`.
- Modified `erp-server/src/main/java/com/example/erp/sales/service/SalesOrderService.java`.
- Modified `erp-server/src/main/java/com/example/erp/sales/service/impl/SalesOrderServiceImpl.java`.
- Modified `erp-server/src/main/java/com/example/erp/sales/mapper/SalesOrderItemMapper.java`.

### Purchase

- Created `erp-server/src/main/java/com/example/erp/purchase/vo/PurchaseOrderVO.java`.
- Created `erp-server/src/main/java/com/example/erp/purchase/vo/PurchaseOrderVOAssembler.java`.
- Modified `erp-server/src/main/java/com/example/erp/purchase/controller/PurchaseOrderController.java`.
- Modified `erp-server/src/main/java/com/example/erp/purchase/service/PurchaseOrderService.java`.
- Modified `erp-server/src/main/java/com/example/erp/purchase/service/impl/PurchaseOrderServiceImpl.java`.

### Inventory

- Created `erp-server/src/main/java/com/example/erp/inventory/vo/InventoryItemVO.java`.
- Created `erp-server/src/main/java/com/example/erp/inventory/vo/InventoryItemVOAssembler.java`.
- Modified `erp-server/src/main/java/com/example/erp/inventory/controller/InventoryController.java`.
- Modified `erp-server/src/main/java/com/example/erp/inventory/service/InventoryService.java`.
- Modified `erp-server/src/main/java/com/example/erp/inventory/service/impl/InventoryServiceImpl.java`.

### Production

- Created `erp-server/src/main/java/com/example/erp/production/vo/ProductionOrderVO.java`.
- Created `erp-server/src/main/java/com/example/erp/production/vo/ProductionOrderVOAssembler.java`.
- Modified `erp-server/src/main/java/com/example/erp/production/controller/ProductionOrderController.java`.
- Modified `erp-server/src/main/java/com/example/erp/production/service/ProductionOrderService.java`.
- Modified `erp-server/src/main/java/com/example/erp/production/service/impl/ProductionOrderServiceImpl.java`.

### Finance

- Created `erp-server/src/main/java/com/example/erp/finance/vo/ReceivableVO.java`.
- Created `erp-server/src/main/java/com/example/erp/finance/vo/ReceivableStatisticsVO.java`.
- Created `erp-server/src/main/java/com/example/erp/finance/vo/ReceivableVOAssembler.java`.
- Modified `erp-server/src/main/java/com/example/erp/finance/controller/ReceivableController.java`.
- Modified `erp-server/src/main/java/com/example/erp/finance/service/ReceivableService.java`.
- Modified `erp-server/src/main/java/com/example/erp/finance/service/impl/ReceivableServiceImpl.java`.

### Customer

- Created `erp-server/src/main/java/com/example/erp/customer/vo/CustomerVO.java`.
- Created `erp-server/src/main/java/com/example/erp/customer/vo/CustomerVOAssembler.java`.
- Modified `erp-server/src/main/java/com/example/erp/customer/controller/CustomerController.java`.
- Modified `erp-server/src/main/java/com/example/erp/customer/service/CustomerService.java`.
- Modified `erp-server/src/main/java/com/example/erp/customer/service/impl/CustomerServiceImpl.java`.

### Supplier

- Created `erp-server/src/main/java/com/example/erp/supplier/vo/SupplierVO.java`.
- Created `erp-server/src/main/java/com/example/erp/supplier/vo/SupplierVOAssembler.java`.
- Modified `erp-server/src/main/java/com/example/erp/supplier/controller/SupplierController.java`.
- Modified `erp-server/src/main/java/com/example/erp/supplier/service/SupplierService.java`.
- Modified `erp-server/src/main/java/com/example/erp/supplier/service/impl/SupplierServiceImpl.java`.

### System User

- Created `erp-server/src/main/java/com/example/erp/system/vo/SysUserVO.java`.
- Created `erp-server/src/main/java/com/example/erp/system/vo/SysUserVOAssembler.java`.
- Modified `erp-server/src/main/java/com/example/erp/system/controller/SysUserController.java`.
- Modified `erp-server/src/main/java/com/example/erp/system/service/SysUserService.java`.
- Modified `erp-server/src/main/java/com/example/erp/system/service/impl/SysUserServiceImpl.java`.

### Shared Call Sites, Tests, and Evidence

- Modified `erp-server/src/main/java/com/example/erp/export/ExcelExportService.java`.
- Extended `erp-server/src/test/java/com/example/erp/contract/ResponseExposureIntegrationTest.java`.
- Modified `erp-web/src/types/domain.ts`.
- Created `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-3-red-proof.log`.
- Created `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-3-green-proof.log`.
- Created `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-3-report.md`.

## Key Design Decisions

- `PageVOMapper.map` preserves total/page/pageSize/order while mapping records without mutating the persistence page.
- Sales list responses use an empty immutable `items` list; sales detail and write/status responses load the joined item projections. This keeps pagination bounded while satisfying detail labels.
- `SalesOrderItemMapper.selectByOrderId` selects columns in record-constructor order and joins inventory data without modifying the entity or schema.
- System-user mapping loads role codes and permissions through the existing mapper methods and resolves the role ID through the existing role table. `SysUserVO` defensively copies both lists and cannot serialize a password field because none exists.
- Receivable `receive` keeps the original post-write state timing: it maps the freshly reloaded entity without calling the detail endpoint's overdue refresh path. This avoids changing the state machine while still adding `customerName`.
- Excel conversion to maps remains only at the workbook boundary; business services now supply named VO page types.

## TDD Evidence

RED command from `E:\erp-houtai-management-system\erp-server`:

```powershell
mvn -Dtest=ResponseExposureIntegrationTest test
```

RED result: exit code `1`; `Tests run: 5, Failures: 2, Errors: 0, Skipped: 0`; `BUILD FAILURE`. Failures showed all eight Controller families exposing persistence entities/raw receivable statistics Map, and the user response missing `departmentName`. Full output is in `task-3-red-proof.log` (22,386 bytes).

GREEN command from `E:\erp-houtai-management-system\erp-server`:

```powershell
mvn -Dtest=ResponseExposureIntegrationTest test
```

Fresh final GREEN result on August 14, 2026 at 14:38:52 +08:00: exit code `0`; `Tests run: 5, Failures: 0, Errors: 0, Skipped: 0`; `BUILD SUCCESS`. Full output is in `task-3-green-proof.log` (3,875 bytes).

The green integration test validates user password exclusion plus department/role labels, sales customer/item labels, purchase supplier labels, receivable customer labels, and reflection-based absence of entity/raw-Map Controller return types.

## Final Verification

Commands were rerun in the requested order after implementation:

1. `cd erp-server; mvn -DskipTests compile`
   - Exit code `0`; `BUILD SUCCESS`; final run completed August 14, 2026 at 14:38:14 +08:00.
2. `cd erp-server; mvn -Dtest=ResponseExposureIntegrationTest test`
   - Exit code `0`; 5 tests, 0 failures, 0 errors, 0 skipped; `BUILD SUCCESS`.
3. `cd erp-server; mvn test`
   - Exit code `0`; 44 tests, 0 failures, 0 errors, 3 skipped; `BUILD SUCCESS`.
4. `cd erp-web; npx vue-tsc -b --pretty false`
   - Exit code `0`; no diagnostics.
5. From repository root:

```powershell
Select-String -Path erp-server/src/main/java/com/example/erp/*/controller/*.java -Pattern 'Result<.*Entity|Result<PageResult<(SalesOrder|PurchaseOrder|InventoryItem|ProductionOrder|Receivable|Customer|Supplier|SysUser)>'
```

   - Exit code `0`; no matches/output.

During implementation, compilation was also run after the domain conversions; all compile runs exited `0` with `BUILD SUCCESS`.

## Self-Review

- Rechecked all ten record field lists against the Task 3 complete VO contract, including field names and order.
- Confirmed every paged business Service/Controller signature is `PageResult<...VO>` and every create/update/status action returns its domain VO.
- Confirmed no `passwordHash` member or password-clearing workaround exists in any Task 3 Controller, VO, or assembler.
- Confirmed the specified Controller scan is empty; the integration reflection assertion additionally rejects both `.entity.` and `java.util.Map` generic return signatures.
- Confirmed no reflection mapping or `ObjectMapper.convertValue` is used by the domain assemblers.
- Confirmed state transition predicates, authorization expressions, endpoint paths, transaction annotations, and database schema files were not changed.
- The root directory is not a Git work tree, so `git diff`, `git diff --check`, and `git status` are not applicable. Review was performed through direct file inspection, compile/test evidence, and targeted source scans.

## Database and External-State Approval Status

- No approval was requested or granted for persistent database writes, migrations, DDL, container operations, image rebuilds, deployment, commits, or remote-state changes.
- None of those operations were executed.
- Maven integration tests used only their configured isolated in-memory H2 test database and the existing `@Sql` test reset scripts; no configured external MySQL/Redis/container state was touched.

## Concerns and Unverified Items

- `AtomicUpdateMySqlRegressionTest` reported 3 environment-gated MySQL tests skipped during `mvn test`. They were not enabled because doing so would require the external database/container path explicitly prohibited for this task. The H2 integration suites and all other tests passed.
- Maven emits existing Mockito/Byte Buddy dynamic-agent warnings on the current JDK. They do not fail the build and were not introduced or suppressed by Task 3.
- No live external MySQL, Redis, deployed API, Docker image, or browser E2E verification was performed, by instruction.

## Fix Round 1: User Projection Determinism, Batch Loading, and Frontend Nullability

### Findings Addressed

- Corrected frontend nullability in `erp-web/src/types/domain.ts`: sales `deliveryDate`, purchase `expectedArrivalDate`, production `plannedStartDate`/`plannedEndDate`, and receivable `dueDate` are now `string | null`; production `productName` is now the required `string` type.
- Changed system-user detail department lookup to return `departmentName: null` for both null and dangling `departmentId` values instead of throwing `EmptyResultDataAccessException`.
- Removed role joins from the paged user query, so each user occupies exactly one page record even when assigned multiple roles.
- Added ordered, set-based active-role and active-permission projections to `SysUserMapper`. The singular `roleId`/`roleCode`/`roleName` tuple always comes from the same first active role ordered by role ID; inactive roles cannot affect the tuple, `roles`, or `permissions`.
- Changed user list/export enrichment from per-user role, permission, and role-ID queries to two bounded association queries per non-empty page: one for active roles and one for active permissions. The existing pageable user count/data behavior is unchanged.
- Preserved existing create/update role assignment behavior: `assignRole` still replaces all assignments with the one requested role.

### Files Changed in Fix Round 1

- Modified `erp-server/src/main/java/com/example/erp/system/mapper/SysUserMapper.java`.
- Modified `erp-server/src/main/java/com/example/erp/system/service/impl/SysUserServiceImpl.java`.
- Modified `erp-server/src/test/java/com/example/erp/contract/ResponseExposureIntegrationTest.java`.
- Modified `erp-web/src/types/domain.ts`.
- Created `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-3-fix-round-1-red-proof.log`.
- Created `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-3-fix-round-1-mapper-red-proof.log`.
- Created `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-3-fix-round-1-green-proof.log`.
- Appended this section to `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-3-report.md`.

### Regression Coverage

`ResponseExposureIntegrationTest` now creates a user with two active roles and one inactive role and verifies:

- page total and record count both remain one record per user;
- `roleId`, `roleCode`, and `roleName` are the coherent tuple from the lowest-ID active role;
- `roles` contains all and only active role codes in deterministic role-ID order;
- `permissions` contains the distinct permissions from active roles only, in deterministic code order;
- null departments and deliberately dangling departments serialize with `departmentName: null` rather than failing;
- users with no active roles expose null singular role fields plus empty `roles`/`permissions` lists;
- the mapper batch methods accept a user-ID set and return ordered active-role/permission projections, making the non-N+1 path directly auditable.

The dangling-department case temporarily disables referential integrity only inside the isolated H2 test, deletes its fixture in `finally`, and immediately restores referential integrity. No persistent database or external container is involved.

### RED Evidence

Behavioral RED command:

```powershell
cd E:\erp-houtai-management-system\erp-server
mvn -Dtest=ResponseExposureIntegrationTest test
```

Result: exit code `1`; `Tests run: 6, Failures: 1, Errors: 0, Skipped: 0`; `BUILD FAILURE`. The new assertion expected 3 page records but received 5 because the role joins duplicated the multi-role user. Full output: `task-3-fix-round-1-red-proof.log` (15,368 bytes).

Set-based mapper API RED command:

```powershell
cd E:\erp-houtai-management-system\erp-server
mvn -Dtest=ResponseExposureIntegrationTest test
```

Result: exit code `1`; test compilation failed with 5 expected missing-symbol errors for `findActiveRoles`, `findActivePermissions`, `UserRoleProjection`, and `UserPermissionProjection`; `BUILD FAILURE`. Full output: `task-3-fix-round-1-mapper-red-proof.log` (5,551 bytes).

### GREEN and Regression Verification

```powershell
cd E:\erp-houtai-management-system\erp-server
mvn -Dtest=ResponseExposureIntegrationTest test
```

Result: exit code `0`; `Tests run: 7, Failures: 0, Errors: 0, Skipped: 0`; `BUILD SUCCESS`. Full output: `task-3-fix-round-1-green-proof.log` (4,435 bytes).

```powershell
cd E:\erp-houtai-management-system\erp-server
mvn test
```

Result: exit code `0`; `Tests run: 46, Failures: 0, Errors: 0, Skipped: 3`; `BUILD SUCCESS`.

```powershell
cd E:\erp-houtai-management-system\erp-web
npx vue-tsc -b --pretty false
```

Result: exit code `0`; no diagnostics.

```powershell
Select-String -Path erp-server/src/main/java/com/example/erp/*/controller/*.java -Pattern 'Result<.*Entity|Result<PageResult<(SalesOrder|PurchaseOrder|InventoryItem|ProductionOrder|Receivable|Customer|Supplier|SysUser)>'
```

Result: exit code `0`; no matches/output.

### Fix-Round Self-Review and Remaining Concerns

- Page/list association enrichment adds exactly two set-based queries for a non-empty page and none for an empty page; it no longer scales query count with user count. The base MyBatis pagination count/data queries remain unchanged.
- The primary role and role-code list come from the same ordered active-role projection rows, eliminating mixed tuples.
- No routes, authorization annotations, state transitions, transaction annotations, workbook columns, Java VO field lists, schema files, migrations, or persistent external state were changed.
- The same existing concerns remain: 3 external-MySQL regression tests are environment-gated/skipped, and Maven prints Mockito/Byte Buddy dynamic-agent warnings.
