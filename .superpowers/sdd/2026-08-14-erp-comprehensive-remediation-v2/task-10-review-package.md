# Task 10 Review Package

## Requirements

- Task brief: `E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\task-10-brief.md`
- Implementer report: `E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\task-10-report.md`

## Change Evidence

- Pre-task snapshot: `E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\pre-task-10`
- Post-task snapshot: `E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\post-task-10`
- No-index diff: `E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\task-10-review-package.diff`
- RED transcript: `E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\task-10-red-proof.log`
- GREEN transcript: `E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\task-10-green-proof.log`

The repository root is not a Git repository. Review the no-index snapshot diff and current source directly; do not expect commits or `git status` evidence.

The initial pre-task snapshot followed the brief's Files list and did not include two later necessary files: `InventoryController.java` (required by Step 6) and `ErpApiIntegrationTest.java` (one stale audit-detail assertion). They appear as full added files in the directory diff even though both existed before Task 10. Treat their full-file entries as current-source evidence, not as proof that Task 10 created those files.

## Binding Constraints

- Customer, supplier, and user request status must be `ActiveStatus`; supplied values persist with `status.name()`. Omitted status defaults to `ACTIVE` on create, while the Task 4 contract that an update with omitted status preserves the stored status must not regress.
- Invalid enum JSON must return HTTP 400 with allowed values `ACTIVE, DISABLED`, and create/update requests with invalid status must leave the database unchanged.
- Customer, supplier, and user phone validation must accept mainland mobile `^1[3-9]\d{9}$` or landline `^0\d{2,3}-?\d{7,8}$` and reject other formats through normal validation handling.
- Audit actions must come from the brief's fixed allow-list and be resolved by explicit HTTP method plus `PathPattern`; numeric path IDs populate `target_id`.
- Create controllers must place the returned resource ID in `AuditContext`; inventory stock-in/stock-out must place the returned item ID there. Filter cleanup must prevent target/failure leakage between reused threads.
- The audit filter must wrap JWT/authentication and authorization outcomes, preserve and rethrow original failures, and record each mapped request at most once. The same filter bean must not also be servlet-auto-registered.
- `AuditLogWriter` must use `REQUIRES_NEW`. Audit persistence failure must not roll back a successful business transaction or replace the original response/failure.
- Audit detail may contain only structured status, exception category, business code, and a body-free summary. It must not contain password, Authorization, Cookie, token/JWT material, request bodies, or full SQL.
- No persistent MySQL/Redis writes, migrations/DDL, Docker rebuilds, deployment, credentials, or remote-state changes belong in this task.

## Reported Verification

- RED: Task 10 integration test 8/8 failed against the old implementation.
- GREEN: Task 10 integration test 8/8 passed in the supplied transcript.
- Controller fresh targeted run: Task 10 integration test 8/8 passed.
- Affected legacy audit assertion: 1/1 passed after updating the structured detail expectation.
- Controller full isolated-H2 Maven run: 69 tests executed, 67 passed, 2 failed, 3 MySQL-gated skipped. Both failures are existing Dashboard assertions for an old fixed month and the removed `2m` range, outside Task 10 production changes.

## Review Focus

1. Verify create and update status semantics independently, including the omitted-update preservation contract for disabled records.
2. Verify every brief action route resolves to the stable code and correct target ID, including create-result IDs, inventory-return IDs, path IDs, and auth actions.
3. Verify the filter order really surrounds JWT, login, authorization, MVC validation, business errors, and successful writes without duplicate registration or ThreadLocal leakage.
4. Verify original exceptions and response statuses survive audit processing, and assess whether the writer failure isolation is correct even though the integration test does not fault-inject the audit database write.
5. Inspect structured detail construction and every logging branch for credential, request-body, SQL, or exception-message leakage.
6. Judge whether tests prove database immutability, one-row-per-request behavior, failure-path audit coverage, target IDs, and sensitive-data exclusion rather than only happy-path wiring.
7. Inspect compatibility with prior Task 4 status-preservation behavior and with the existing `ErpApiIntegrationTest` audit assertion change.

## Required Verdict

Report both spec compliance and code quality. List findings by severity with exact file/line references. Explicitly state open Critical, Important, and Minor counts and whether Task 10 is approved. Write the complete review to `E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\task-10-review.md` and return only the verdict, counts, and report path.
