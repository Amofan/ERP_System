# Task 11 Preparation Fix Round 1 Review Package

## Scope

Re-review only the original Important fresh-volume seed finding from `task-11-preparation-review.md` and check for regressions introduced by its fix.

Read:

1. `task-11-preparation-review.md` - original finding.
2. `task-11-preparation-fix-round-1-dispatch.md` - required fix and boundaries.
3. `task-11-preparation-fix-round-1-review-package.diff` - complete fix-only source diff.
4. `task-11-report.md` - appended Fix Round 1 report.
5. Current `sql/data.sql` and `FlywayMigrationMySqlTest.java` for line-level verification.

## Evidence

- RED: `task-11-preparation-fix-round-1-red.log`
  - the real schema/permission/data path created seven rows but the assertion found seven parent-timestamp mismatches; 1/1 failed as expected.
- GREEN: `task-11-preparation-fix-round-1-green.log`
  - all disposable MySQL scenarios 3/3 passed;
  - ordinary H2 regression 9/9 passed;
  - post-test Docker listing contained no running containers.
- Fix-only manifest shows only `sql/data.sql` and `FlywayMigrationMySqlTest.java` changed among snapshotted source files.
- V1, V2, schema, application/Compose defaults, `SalesOrderItem.java`, README, and dependency versions are unchanged in this round.
- RED/GREEN log scan found no test password, Bearer material, JSON password, or JWT-shaped match.

## Review questions

- Does `sql/data.sql` now seed all seven order-item rows with the exact parent order timestamps without adding defaults/triggers or weakening constraints?
- Does the new test execute the real root schema, permission, and data scripts in Compose order in a third independent disposable MySQL container?
- Do the row-count and mismatch assertions catch both missing rows and incorrect/null timestamps?
- Did the fix stay within preparation scope and avoid any persistent Compose volume or entity/deployment change?
- Did it introduce any new Critical, Important, or Minor regression?

The already documented Flyway 11.7.2/MySQL 8.4 warning is outside this fix finding. Confirm it remains a pre-Step-8 concern rather than reopening it as this round's defect unless the fix materially worsened it.

## Contract

Do not edit source and do not rerun tests. Write `task-11-preparation-fix-round-1-review.md` with verdict `APPROVED` or `CHANGES_REQUESTED`, precise absolute file/line references, original finding disposition, new findings, final counts, and checkpoint eligibility limited to Task 11 preparation Steps 1-6.
