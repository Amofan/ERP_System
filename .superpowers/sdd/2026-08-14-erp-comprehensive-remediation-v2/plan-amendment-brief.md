# Plan Safety Amendment Brief

## Scope

Amend `docs/superpowers/plans/2026-08-14-erp-comprehensive-remediation-v2.md` and the Phase 0 audit artifacts only. Do not modify application source, run migrations, rebuild containers, or write to MySQL.

## Verified findings to resolve

1. The global constraint requires a test-evidence and changed-file checkpoint after every task, but the plan only creates an initial and final manifest. Add one persistent checkpoint ledger, preferably `docs/audits/2026-08-14-remediation-checkpoints.md`, and a global protocol requiring the controller to append task number, changed files, commands, exit/results, unverified items, and database approval state after every task. Add Task 0 steps/files to initialize it. Record already completed Task 0 and Task 1 accurately; Task 1 has fresh red/green logs in the SDD workspace and frontend `vue-tsc` evidence in its report.

2. Split Task 11 logically into an ungated preparation stage (current Steps 1-6: dependency/config/migration/test/schema preparation, no persistent DDL and no entity deployment) and a gated persistent stage (current Steps 7-10: approval, backup, migration, entity change/deployment). Update the phase graph and dependency bullets so Task 12, Task 13, and Task 14 may proceed after Task 11 preparation even if persistent DDL approval is pending. The gated stage must remain required before claiming P2-04 and source-current Compose verification complete.

3. Fix the Flyway rollback procedure. Dropping the two columns alone leaves successful V2 history behind. Specify an explicitly approved, bounded rollback that stops code requiring the columns, drops only the two V2 columns, removes exactly the successful version `2` row from `flyway_schema_history` (or restores a verified pre-V2 backup including history state), checks affected row counts, retains the baseline row, and verifies schema/history/business row counts. State that rollback is also a high-risk database operation requiring confirmation.

4. Replace Task 15's recursive root secret scan. Use an allow-list of source/config/document extensions and paths, exclude `.env` secret files, SQL dumps/backups, `.superpowers`, dependencies, build/test output, images and binaries. Output only `Path` and `LineNumber`, never matching line contents. Keep placeholder and known-hardcoding scans similarly bounded.

5. Add a Task 0 read-only prerequisite check for `REPORT_VIEWER` in the current persistent MySQL. Current verified result on 2026-08-14 is `REPORT_VIEWER ACTIVE`; record it in `docs/audits/2026-08-14-remediation-baseline.md`. If absent in another environment, the plan may prepare bounded idempotent DML but must require separate confirmation before executing it.

## Constraints

- Preserve all product behavior, KPI/visual rules, task numbering, P1/P2 scope, and the persistent-MySQL confirmation gate.
- Do not introduce placeholders.
- Do not claim Task 1 complete in the plan itself; the controller/reviewer will decide after review.
- Use `apply_patch` for edits.
- Write a report to `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/plan-amendment-report.md` listing exact sections changed and read-only validation commands/results.
