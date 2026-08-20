# Task 10 Report

## Status

DONE_WITH_CONCERNS

Task 10 的隔离 H2 集成测试已通过；全量测试仍有两个与本任务无关的 dashboard 日期窗口失败，因此不宣称整个仓库全绿。

## Actual Changes

- `erp-server/src/main/java/com/example/erp/customer/dto/CustomerRequest.java`
- `erp-server/src/main/java/com/example/erp/supplier/dto/SupplierRequest.java`
- `erp-server/src/main/java/com/example/erp/system/dto/SysUserRequest.java`
- `erp-server/src/main/java/com/example/erp/customer/service/impl/CustomerServiceImpl.java`
- `erp-server/src/main/java/com/example/erp/supplier/service/impl/SupplierServiceImpl.java`
- `erp-server/src/main/java/com/example/erp/system/service/impl/SysUserServiceImpl.java`
- `erp-server/src/main/java/com/example/erp/customer/controller/CustomerController.java`
- `erp-server/src/main/java/com/example/erp/supplier/controller/SupplierController.java`
- `erp-server/src/main/java/com/example/erp/system/controller/SysUserController.java`
- `erp-server/src/main/java/com/example/erp/sales/controller/SalesOrderController.java`
- `erp-server/src/main/java/com/example/erp/purchase/controller/PurchaseOrderController.java`
- `erp-server/src/main/java/com/example/erp/production/controller/ProductionOrderController.java`
- `erp-server/src/main/java/com/example/erp/inventory/controller/InventoryController.java`
- `erp-server/src/main/java/com/example/erp/audit/AuditAction.java`
- `erp-server/src/main/java/com/example/erp/audit/AuditTargetResolver.java`
- `erp-server/src/main/java/com/example/erp/audit/AuditContext.java`
- `erp-server/src/main/java/com/example/erp/audit/AuditLogWriter.java`
- `erp-server/src/main/java/com/example/erp/audit/AuditLogFilter.java`
- `erp-server/src/main/java/com/example/erp/config/SecurityConfig.java`
- `erp-server/src/main/java/com/example/erp/common/GlobalExceptionHandler.java`
- `erp-server/src/test/java/com/example/erp/audit/AuditAndStatusIntegrationTest.java`
- `erp-server/src/test/java/com/example/erp/ErpApiIntegrationTest.java` (stale audit-detail assertion updated)
- `task-10-red-proof.log` and `task-10-green-proof.log`

## RED/GREEN Evidence

Command in both proof files:

```powershell
cd erp-server
mvn -Dtest=AuditAndStatusIntegrationTest test
```

- RED: `Tests run: 8, Failures: 8, Errors: 0`; `BUILD FAILURE`.
- GREEN: `Tests run: 8, Failures: 0, Errors: 0`; `BUILD SUCCESS`.

## Implementation Mapping

- Customer, supplier and user request DTOs now use `ActiveStatus`; omitted status is defaulted by each Service to `ACTIVE`, supplied values persist with `status.name()`.
- Customer, supplier and user phone validation uses `^(1[3-9]\\d{9}|0\\d{2,3}-?\\d{7,8})$`.
- `HttpMessageNotReadableException` enum failures return HTTP 400 with `状态值无效，允许值：ACTIVE, DISABLED`; validation, authentication and business failures set fixed low-sensitivity audit categories.
- `AuditAction` contains the brief allow-list. `AuditTargetResolver` uses HTTP method plus `PathPattern`; only numeric path IDs become `target_id`.
- `AuditContext` carries create-result IDs and failure metadata and is cleared in filter `finally`.
- Sales, purchase, production, customer, supplier and user create controllers set the actual returned ID. Inventory stock-in/stock-out set the returned item ID.
- `AuditLogFilter` wraps the complete Security chain, preserves/rethrows original failures, writes at most one mapped audit row, and catches audit persistence failures without changing the response. Its disabled `FilterRegistrationBean` remains in place to prevent servlet auto-registration.
- `AuditLogWriter.write` uses `REQUIRES_NEW` and writes only structured status/category/business-code detail; request bodies and sensitive headers are never copied.

## Sensitive Information Evidence

- `AuditAndStatusIntegrationTest` asserts status and rejects `password`, `authorization`, `cookie`, `token`, `jwt`, and SQL verb fragments in every inspected detail.
- A proof-log scan returned `NO_CREDENTIAL_MATERIAL_MATCHES` for JWT-like values, Bearer material, test credentials and the sentinel secret.

## Additional Verification

- `mvn -Dtest=ErpApiIntegrationTest#salesOrderTotalIsCalculatedFromValidatedLineItems test`: `1/1` passed after updating the stale `HTTP 200` detail assertion.
- A full isolated H2 run reached `69` tests with `3` failures before that stale assertion was updated: two pre-existing rolling-date dashboard assertions and the stale audit-detail assertion. The stale assertion was fixed and its test passed in the targeted rerun.
- No MySQL/Redis persistence, migration/DDL, Docker rebuild, deployment, remote state change, or credential access was performed.

## Self-Review

- Security order is explicit: audit filter wraps JWT processing and security outcomes; servlet registration is disabled.
- Action routing is allow-listed and path IDs are structurally parsed.
- Business exceptions are not swallowed; audit failures are isolated and logged with only action/status/error category.
- No unrelated production refactor was included. InventoryController was included because the brief explicitly requires stock target IDs.

## Unverified / Residual Risk

- The audit-writer database-failure branch is code-reviewed but not fault-injected in this H2 integration class.
- The two rolling dashboard date assertions remain outside Task 10 scope and still fail in the current full-suite run.
- There is no persistent-database migration or deployment verification by design.

## Database Approval

NOT_REQUESTED: only the isolated H2/test profile was used; no persistent database write or schema operation was executed.

---

## Fix Round 1

### Status

DONE

### Findings addressed

1. Customer, supplier, and user updates now preserve the stored status when `status` is omitted; create still defaults null to `ACTIVE`, and supplied values still persist through `name()`.
2. The existing user `PUT` endpoint now distinguishes a typed role change from an ordinary profile update. `AuditContext` carries an `AuditAction` override, the controller sets `USER_ROLE_CHANGE` only when the current and requested role IDs differ, and the filter prefers that typed override without parsing raw request text.
3. An exception escaping the downstream chain is audited with effective status 500 when the response still has a non-error status. The original exception/error is rethrown unchanged.
4. Test coverage now includes all 38 current method/path action mappings, filter failure and writer-failure isolation, context cleanup, omitted-update preservation for all three master-data types, ordinary user update versus role change, and inventory returned target ID.

### Changed files

- `erp-server/src/main/java/com/example/erp/customer/service/impl/CustomerServiceImpl.java`
- `erp-server/src/main/java/com/example/erp/supplier/service/impl/SupplierServiceImpl.java`
- `erp-server/src/main/java/com/example/erp/system/service/impl/SysUserServiceImpl.java`
- `erp-server/src/main/java/com/example/erp/system/controller/SysUserController.java`
- `erp-server/src/main/java/com/example/erp/audit/AuditContext.java`
- `erp-server/src/main/java/com/example/erp/audit/AuditLogFilter.java`
- `erp-server/src/test/java/com/example/erp/audit/AuditAndStatusIntegrationTest.java`
- `erp-server/src/test/java/com/example/erp/audit/AuditTargetResolverTest.java`
- `erp-server/src/test/java/com/example/erp/audit/AuditLogFilterTest.java`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-10-fix-round-1-red.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-10-fix-round-1-green.log`

### RED evidence

Command:

```powershell
mvn '-Dtest=AuditAndStatusIntegrationTest,AuditTargetResolverTest,AuditLogFilterTest' test
```

Result: exit 1 during test compilation because `AuditContext.setAction/getAction` did not exist. Three compilation errors proved the role-action override contract was absent before the production fix.

### GREEN evidence

- Task 10 integration plus resolver/filter tests: 52/52 passed (`11 + 38 + 3`).
- Existing `LookupControllerIntegrationTest`: 9/9 passed, including the prior omitted-user-status contract.
- Affected legacy audit assertion: 1/1 passed.
- Full isolated-H2 Maven run: 113 executed, 2 failed, 3 MySQL-gated skipped. The only failures remain the two pre-existing Dashboard assertions for the old fixed month and removed `2m` range; all Task 10 tests passed in that run.
- All Task 10 proof logs were mechanically sanitized after execution; scans found zero JWT, unredacted Bearer, password JSON, or plain test-password matches.

### Self-review

- No public endpoint was added. Role-change classification uses typed current/requested role IDs and a typed context action.
- Filter entry and nested `finally` clear target, action, and failure state; unit tests prove no cross-invocation leakage.
- Audit writer runtime failure cannot replace either a successful response or an escaping original `ServletException`.
- Effective failure status is calculated for audit only and does not mutate the original response.

### Unverified / remaining

- The repository-wide Maven suite is not green because of two Task 7-era stale Dashboard assertions. They are outside this fix diff and remain explicit follow-up work before the final Task 15 gate.
- No persistent MySQL/Redis, Compose, deployment, migration/DDL, credential, or remote-state verification was performed.

### Database approval

NOT_REQUESTED: all tests used the isolated H2/test profile; no persistent database or schema operation was executed.
