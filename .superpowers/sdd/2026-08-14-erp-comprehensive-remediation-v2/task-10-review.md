# Task 10 Independent Review

## Verdict

**CHANGES_REQUESTED - Task 10 is not approved.**

Open findings: **Critical 0, Important 3, Minor 1**.

The implementation establishes most of the intended typed-status and structured-audit framework, but it violates the binding omitted-update contract and leaves one allow-listed audit action unreachable. Its exception-path audit status can also disagree with the eventual HTTP response. These are functional audit and master-data correctness issues, not documentation-only concerns.

## Review Basis

- Read the task brief, implementer report, and binding review package.
- Inspected `task-10-review-package.diff` and the current source directly.
- Used the supplied RED/GREEN transcripts as historical evidence only: RED reports 8/8 failures and GREEN reports 8/8 passes for `AuditAndStatusIntegrationTest`.
- Per review instructions, did not rerun tests and did not edit production code.
- The repository root is not a Git repository, so no commit or `git status` evidence was expected.

## Findings

### Important 1 - Omitted update status reactivates disabled customers, suppliers, and users

The binding contract says omission defaults to `ACTIVE` only on create; update omission must preserve the stored status. All three services instead unconditionally write `(request.status() == null ? ACTIVE : request.status()).name()` during both create and update:

- `E:\erp-houtai-management-system\erp-server\src\main\java\com\example\erp\customer\service\impl\CustomerServiceImpl.java:38-49`
- `E:\erp-houtai-management-system\erp-server\src\main\java\com\example\erp\supplier\service\impl\SupplierServiceImpl.java:37-48`
- `E:\erp-houtai-management-system\erp-server\src\main\java\com\example\erp\system\service\impl\SysUserServiceImpl.java:50-65`

Consequently, editing any disabled record while omitting `status` silently changes it to `ACTIVE`. For a system user this can reactivate an account as a side effect of changing profile, department, or role data. The current source directly conflicts with the existing regression expectation in `E:\erp-houtai-management-system\erp-server\src\test\java\com\example\erp\lookup\LookupControllerIntegrationTest.java:173-188`, which creates a disabled user, updates it without `status`, and expects it to remain disabled.

Required change: distinguish create from update. On create, default a null status to `ACTIVE`; on update, call `setStatus(request.status().name())` only when status is present. Add equivalent omitted-update coverage for customer and supplier, and retain the existing user contract.

### Important 2 - `user.role_change` is allow-listed but can never be emitted

`USER_ROLE_CHANGE` is declared at `E:\erp-houtai-management-system\erp-server\src\main\java\com\example\erp\audit\AuditAction.java:32-37`, but the explicit route table has no route mapped to it. The only user update route is mapped to `USER_UPDATE` at `E:\erp-houtai-management-system\erp-server\src\main\java\com\example\erp\audit\AuditTargetResolver.java:49-54`.

At the same time, `roleId` is mandatory in `E:\erp-houtai-management-system\erp-server\src\main\java\com\example\erp\system\dto\SysUserRequest.java:13-15`, and every user update calls `assignRole(...)` in `E:\erp-houtai-management-system\erp-server\src\main\java\com\example\erp\system\service\impl\SysUserServiceImpl.java:54-56`. A real role change therefore produces `user.update`, while the required stable `user.role_change` code is dead.

Required change: provide an explicit method-plus-`PathPattern` role-change route and endpoint, or define an equally explicit route/action contract that can distinguish role changes without inspecting arbitrary request text. Add an integration assertion for the emitted action and numeric target ID.

### Important 3 - An exception escaping the downstream chain can be recorded with status 200

The filter captures and rethrows downstream failures at `E:\erp-houtai-management-system\erp-server\src\main\java\com\example\erp\audit\AuditLogFilter.java:31-39`, then persists the audit row from `finally` at lines 40-47. The writer receives `response.getStatus()` at lines 51-66.

For failures already translated inside Spring Security or MVC, the response status is available and this works. For an exception or error that escapes the downstream filter/servlet chain, however, the outer servlet container establishes the final 500 response only after this filter's `finally` completes. The audit row can therefore contain `status=200;exception=request_failure` while the caller receives a 500. That violates the requirement that structured detail record the request's status and makes failure telemetry misleading.

Required change: when `originalFailure` is non-null and the response has not already acquired an error status, persist an effective failure status (normally 500) without mutating or replacing the original response/exception. Add a filter-level failure-path test that proves both the propagated failure and the stored status.

### Minor 1 - The targeted integration suite proves only a narrow subset of the binding audit matrix

The audit assertions in `E:\erp-houtai-management-system\erp-server\src\test\java\com\example\erp\audit\AuditAndStatusIntegrationTest.java:133-200` exercise only `customer.update`, `customer.create`, and `auth.login`. Create-result target and ThreadLocal cleanup are tested only through customer creation at lines 147-170.

The suite does not prove the route/action and target-ID contracts for sales, purchase, production, inventory stock-in/out, finance, supplier, user status/reset/role actions, or `auth.change_password`. It also omits the binding omitted-update preservation cases and does not fault-inject `AuditLogWriter` failure. Thus the supplied 8/8 GREEN transcript does not establish the full Task 10 contract and did not protect against the confirmed status regression.

Required change: add focused parameterized resolver tests for every route/action/target pair, controller integration tests for create-return and inventory-return IDs, omitted-update tests for all three master-data types, and a writer-failure isolation test. The integration suite need not duplicate every business workflow if the resolver and context boundaries are tested directly.

## Spec Compliance Summary

### Compliant in current source

- Customer, supplier, and user DTO status fields use `ActiveStatus`.
- Supplied enum values persist via `name()`; Jackson invalid enum values are normalized to HTTP 400 with `ACTIVE, DISABLED`.
- The shared mobile/landline regex is correctly present on all three phone fields.
- Create requests with omitted status default to `ACTIVE`.
- Enable/disable routes use server-selected enum values rather than arbitrary request bodies.
- The route resolver uses explicit HTTP method plus `PathPattern`, and numeric `{id}` values become targets.
- Sales, purchase, production, customer, supplier, and user create controllers set returned IDs in `AuditContext`; inventory operations set returned item IDs.
- `AuditContext` is cleared at filter entry and in an unconditional nested `finally`.
- Audit precedes the JWT filter in the Security chain, and servlet auto-registration of the same audit bean is disabled.
- `AuditLogWriter.write` uses `REQUIRES_NEW`; runtime audit persistence failures are caught without replacing the business response.
- Stored detail is limited to status, exception category, and business code. The audit failure warning logs only action, status, and exception class.
- No persistent database, migration, Docker, deployment, credential, or remote-state operation is evidenced by the reviewed change package.

### Non-compliant or not adequately proven

- Update omission does not preserve disabled status.
- `user.role_change` has no resolvable route and is not emitted for actual role changes.
- Escaping exception paths can persist a status that differs from the eventual response.
- The targeted tests do not establish the full action/target matrix, writer-failure isolation, or all status-preservation cases.

## Code Quality Assessment

The audit decomposition is directionally sound: enum actions, a dedicated resolver, request-scoped context, a separately transactional writer, explicit filter ordering, and low-sensitivity detail are clearer and safer than the prior raw HTTP-text audit. Cleanup and runtime writer-failure handling are concise.

The main quality weakness is that create and update semantics were collapsed into shared setters without respecting their different null contracts. The route table also lacks a completeness test against the action contract, allowing a declared action to remain unreachable. The filter's effective-status calculation needs to account for failures whose final response is determined outside its own `finally` block.

## Final Gate

**Not approved.** Resolve all three Important findings and add regression coverage before Task 10 proceeds. Minor test-matrix expansion should be completed with the fixes because it is the primary guard against recurrence.
