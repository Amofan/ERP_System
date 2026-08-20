# Task 15 Final Review

## Verdict

`CHANGES_REQUESTED`

| Severity | Count |
|---|---:|
| Critical | 0 |
| Important | 2 |
| Minor | 2 |

## Important Findings

### 1. README overstates the safety of ordinary Maven runs

`README.md:103` says ordinary `mvn test` does not connect to MySQL. That is only true when `MYSQL_TEST_URL` is absent. `erp-server/src/test/java/com/example/erp/AtomicUpdateMySqlRegressionTest.java:25` enables the class whenever that environment variable is non-empty, and lines 92-103 open the configured connection and perform transactional writes before rollback. A shell retaining the three MySQL test variables can therefore make an ordinary full Maven run connect to the persistent database, contrary to the README's unconditional statement.

This does not show that Task 15 touched MySQL: the retained Task 15 evidence says the variables were unset and the three tests skipped. It does make the updated runtime documentation factually unsafe. Qualify the README statement with the unset-variable condition, or add a separate explicit opt-in gate so ordinary Maven cannot select the persistent test merely because credentials remain in the environment.

### 2. The final checkpoint evidence trail is not self-consistent

`docs/audits/2026-08-14-remediation-checkpoints.md:1030` cites `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-15-typecheck.log`, but that file does not exist. It is the only missing path among the checkpoint's 152 `Evidence paths` entries. The typecheck pass is stated in the checkpoint and final verification report, but the specifically cited fresh artifact cannot be inspected.

The same checkpoint also says at line 1005 that bounded scan results are recorded in both the Task 15 report and final verification report. Neither document records the actual `0` placeholder, `0` known-hardcode, `27` sensitive-candidate, `0` real-secret review result; those numbers exist only in `task-15-scan-final-summary.log` and `task-15-scan-final.log`, neither of which is listed in the Task 15 evidence paths.

Retain and cite the typecheck output, or remove the nonexistent reference and clearly identify the available proof. Add the final scan result to the verification table and cite both final scan logs. Until then, Step 11's final evidence package and the checkpoint's factual claims are incomplete even though the underlying commands may have succeeded.

## Minor Findings

### 1. An extra historical plan edit is reasonable but unrecorded

`task-15-no-index.diff:957-968` shows that `docs/superpowers/plans/2026-08-14-erp-plan-gap-closure.md:565-570` was also changed, although it is absent from the Task 15 brief's file list, the checkpoint changed-files list at lines 975-988, and the Task 15 report's documentation summary at lines 24-30.

Splitting the literal placeholder pattern is a behavior-preserving way to stop the older plan's own scan example from matching itself, so the edit is technically reasonable. It still needs to be disclosed as an out-of-list documentation change with that rationale; otherwise the final no-Git change inventory is not complete at the human-readable checkpoint/report layer.

### 2. The real report KPI repair no longer enforces the accepted display format

`erp-web/e2e/real-adapter.spec.ts:224` changed the assertion to `toContainText('13,600')`. This passes for both `13,600` and `13,600.00`, so it fixes the stale failure but does not protect the accepted Task 14 no-decimal format described in `task-15-report.md:13` and `docs/audits/2026-08-14-remediation-verification.md:17-18`.

Use an exact assertion on the relevant KPI value element, or an anchored expression, if this test is intended to guard the formatting decision. This is non-blocking because the shared view also has visual regression coverage, but the current real-adapter assertion is weaker than the report implies.

## Confirmed Conformance

- The Task 15 plan checkboxes are honest: persistent MySQL atomic, fresh Flyway Testcontainers, Compose E2E, Compose/backend/Redis health, persistent V2 verification and deployment remain unchecked and explicitly unexecuted.
- The 42-chapter audit keeps Chapter 19 as `Prepared; persistent pending`, Chapter 31 as pending product decision, Chapters 4/37 as reasonable deviations, and Chapters 39/42 as partial/approval-gated. It does not present the persistent environment as accepted.
- Task 0 through Task 15 each have one checkpoint section. Across all checkpoint evidence paths, only the Task 15 typecheck path is missing.
- The final manifest has 282 entries and SHA-256 `5E8FF2671B9E980F12F2522E015D8856C3D1D793B4B9E6E761A11D84ECED3DBE`; every entry matches the current file length and timestamp. The pre/post snapshot manifests have 281/283 entries with the hashes stated in the verification/report, and every post-snapshot file hash matches both its manifest and the current workspace.
- The backend Dashboard and Flyway test changes are reasonable for the current safe scope. The retained logs support the reported 30-test RED/GREEN cycle and ordinary Maven `116` total with `6` gated skips; fresh Flyway behavior remains correctly unclaimed.
- Retained logs support Mock `37/37` and isolated-H2 real-adapter `12/12`. The current-stage acceptance does not require visual perfection, and no finding here reopens Task 14's accepted visual limits.

## Review Limits

This review was static and evidence-based. It did not run Maven, npm, Playwright, Docker, MySQL, Flyway, Compose, migrations, health checks, services, deployments or remote operations. Read-only checks covered file existence, checkpoint completeness, current/snapshot hashes, manifest consistency and the no-index diff; the no-index check returned the expected non-empty-diff exit with line-ending warnings and no whitespace-error diagnostics.
