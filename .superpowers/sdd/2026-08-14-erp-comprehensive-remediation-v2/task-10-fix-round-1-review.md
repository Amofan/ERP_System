# Task 10 Fix Round 1 Independent Re-review

## Verdict

**APPROVED - Task 10 is approved within the requested scope.**

All original findings are addressed. Scoped open findings: **Critical 0, Important 0, Minor 0**. No new regressions were found in the fix-only change set.

The repository-wide Maven suite is still not green because of the two previously identified Dashboard assertions for an old fixed month and the removed `2m` range. Those failures are outside Task 10 and do not block this scoped approval.

## Review Basis

- Read the Task 10 brief, original review, Fix Round 1 dispatch, updated implementer report, fix-only snapshot diff, and supplied RED/GREEN transcripts.
- Inspected the current production and test source for every changed behavior and the protected regression constraints.
- Confirmed the nine Fix Round 1 production/test files inspected in current source match their post-fix snapshot SHA-256 hashes.
- Per the review package, did not rerun tests and did not edit production code. Test results below are supplied historical evidence from the sanitized transcripts.
- The project root is not a Git repository, so no commit or `git status` evidence was expected.

## Original Findings

### Important 1 - ADDRESSED: omitted update status now preserves stored status

Customer and supplier create/update paths pass an explicit `creating` flag, write a supplied enum with `name()`, default omission to `ACTIVE` only during create, and leave the existing value untouched during update:

- `E:\erp-houtai-management-system\erp-server\src\main\java\com\example\erp\customer\service\impl\CustomerServiceImpl.java:38-50`
- `E:\erp-houtai-management-system\erp-server\src\main\java\com\example\erp\supplier\service\impl\SupplierServiceImpl.java:37-49`

User creation initializes `ACTIVE` before applying the request, while the shared apply method overwrites status only when the request supplies a typed value. User update therefore preserves the loaded status on omission:

- `E:\erp-houtai-management-system\erp-server\src\main\java\com\example\erp\system\service\impl\SysUserServiceImpl.java:50-56`
- `E:\erp-houtai-management-system\erp-server\src\main\java\com\example\erp\system\service\impl\SysUserServiceImpl.java:61-72`

The integration regression explicitly sets customer, supplier, and user rows to `DISABLED`, performs omitted-status updates, and verifies all three remain `DISABLED` at `E:\erp-houtai-management-system\erp-server\src\test\java\com\example\erp\audit\AuditAndStatusIntegrationTest.java:202-225`. Create omission remains covered in production for all three types and by the customer create assertion at lines 126-130.

### Important 2 - ADDRESSED: existing user PUT distinguishes role changes

The existing `PUT /api/system/users/{id}` reads the typed current `Long roleId`, compares it with the typed requested `Long roleId` using `Objects.equals`, and sets the typed `USER_ROLE_CHANGE` override only when they differ. Otherwise the resolver-provided `USER_UPDATE` remains in effect:

- `E:\erp-houtai-management-system\erp-server\src\main\java\com\example\erp\system\controller\SysUserController.java:54-61`
- `E:\erp-houtai-management-system\erp-server\src\main\java\com\example\erp\system\vo\SysUserVO.java:6-16`
- `E:\erp-houtai-management-system\erp-server\src\main\java\com\example\erp\system\dto\SysUserRequest.java:8-15`

`AuditContext` carries the typed action and removes the entire thread-local state on clear at `E:\erp-houtai-management-system\erp-server\src\main\java\com\example\erp\audit\AuditContext.java:16-36`. The filter prefers that override while retaining the resolver target ID at `E:\erp-houtai-management-system\erp-server\src\main\java\com\example\erp\audit\AuditLogFilter.java:58-67`.

The integration test proves an unchanged role emits exactly one `user.update` row and a changed role emits exactly one `user.role_change` row, both with target ID `2`, at `E:\erp-houtai-management-system\erp-server\src\test\java\com\example\erp\audit\AuditAndStatusIntegrationTest.java:227-246`. The helper's exact-one assertion is at lines 271-275. No public endpoint was added, and the once-per-request/disabled servlet-registration arrangement remains intact.

### Important 3 - ADDRESSED: escaping failures use effective audit status 500

The filter retains and rethrows the original `ServletException`, `IOException`, `RuntimeException`, or `Error` unchanged. During audit persistence it derives an audit-only status of 500 when a captured downstream failure escaped while the response still reports a status below 400; an existing error status is preserved:

- `E:\erp-houtai-management-system\erp-server\src\main\java\com\example\erp\audit\AuditLogFilter.java:25-48`
- `E:\erp-houtai-management-system\erp-server\src\main\java\com\example\erp\audit\AuditLogFilter.java:51-70`

The filter-level regression uses the same original `ServletException` instance, verifies it is rethrown by identity, verifies status 500 is passed to the writer, injects a writer `RuntimeException`, and confirms context cleanup at `E:\erp-houtai-management-system\erp-server\src\test\java\com\example\erp\audit\AuditLogFilterTest.java:31-50`. A separate success-path test proves writer failure leaves the business status unchanged at lines 53-73.

### Minor 1 - ADDRESSED: audit regression matrix is materially complete

The parameterized resolver test enumerates all 38 current method/path mappings and asserts both stable action and parsed target ID at `E:\erp-houtai-management-system\erp-server\src\test\java\com\example\erp\audit\AuditTargetResolverTest.java:15-70`.

The remaining binding behaviors are covered as follows:

- Omitted-update preservation for all three master-data types: `AuditAndStatusIntegrationTest.java:202-225`.
- Ordinary user update versus role change, numeric target, and exact-one action rows: `AuditAndStatusIntegrationTest.java:227-246` and `271-279`.
- Create-result target and no target leak into a following validation failure: `AuditAndStatusIntegrationTest.java:147-170`.
- Returned inventory item target: `AuditAndStatusIntegrationTest.java:248-259`.
- Target, action, and failure-state cleanup across filter invocations: `AuditLogFilterTest.java:76-107`.
- Writer failure isolation for both success and the escaping-original-failure path: `AuditLogFilterTest.java:31-73`.

The supplied GREEN transcript reports `AuditAndStatusIntegrationTest` 11/11, `AuditLogFilterTest` 3/3, and `AuditTargetResolverTest` 38/38, totaling 52/52.

## Regression Guard Review

No weakening was found in the requested protected areas:

- Invalid `ActiveStatus` values still map to HTTP 400 with the fixed allow-list message at `E:\erp-houtai-management-system\erp-server\src\main\java\com\example\erp\common\GlobalExceptionHandler.java:37-45`; create/update no-write regressions for customer, supplier, and user remain at `AuditAndStatusIntegrationTest.java:37-104`.
- Audit detail remains limited to status, exception category, and optional business code at `E:\erp-houtai-management-system\erp-server\src\main\java\com\example\erp\audit\AuditLogWriter.java:16-33`.
- Audit writes still use `Propagation.REQUIRES_NEW` at `AuditLogWriter.java:16-19`.
- Audit filter order remains before JWT, and servlet auto-registration remains disabled at `E:\erp-houtai-management-system\erp-server\src\main\java\com\example\erp\config\SecurityConfig.java:51-52` and `63-68`.
- Writer runtime failures remain caught with only action, status, and exception class logged at `AuditLogFilter.java:64-70`.
- The fix-only production changes are confined to status semantics, typed role-action override/context, and effective failure status. No database schema, migration, persistent database, Docker, deployment, credential, or remote-state operation appears in the reviewed evidence. The supplied verification used the tests' isolated H2 profile; three MySQL-gated tests were skipped in the full run.

## Verification Evidence

- RED transcript: expected test compilation failure because `AuditContext.setAction/getAction` did not yet exist; exit code 1.
- GREEN targeted Task 10 run: 52 tests, 0 failures, 0 errors, 0 skipped; build success.
- Existing lookup regression: 9 tests, all passed.
- Affected legacy audit assertion: 1 test, passed.
- Full isolated-H2 Maven run: 113 executed, 2 failures, 0 errors, 3 MySQL-gated skips. The two failures are the previously identified out-of-scope Dashboard assertions; all Task 10 tests passed in that run.

These results were not rerun during this read-only re-review.

## Final Counts

- Original findings: Critical 0, Important 3, Minor 1.
- Addressed: Critical 0, Important 3, Minor 1.
- Open original findings: Critical 0, Important 0, Minor 0.
- New regressions: Critical 0, Important 0, Minor 0.
- Final scoped open count: **0**.

## Final Gate

**APPROVED.** Task 10 Fix Round 1 closes every original finding and preserves the reviewed security, audit, and H2-only constraints. The two unrelated Dashboard test failures remain explicit repository-level follow-up work but do not alter this scoped verdict.
