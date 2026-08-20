# Plan Safety Amendment Report

## Status

DONE_WITH_CONCERNS

## Scope and safety

- Amended only the approved implementation plan, the two named Phase 0 audit artifacts, and this report.
- Used `apply_patch` for every write.
- Did not modify application source, run database writes/migrations, rebuild containers, deploy code, or output credentials/matching line contents.
- The `REPORT_VIEWER ACTIVE` baseline entry records the read-only result already verified by the 2026-08-14 safety preflight; this amendment did not re-query or write the database.

## Files changed

- `docs/superpowers/plans/2026-08-14-erp-comprehensive-remediation-v2.md`
- `docs/audits/2026-08-14-remediation-baseline.md`
- `docs/audits/2026-08-14-remediation-checkpoints.md` (created)
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/plan-amendment-report.md` (created)

## Exact sections amended

### Implementation plan

1. `Global Constraints`
   - Added the mandatory append-only per-Task checkpoint protocol and required fields: Task number, changed files, commands, exit/results, unverified items, and database approval state.
2. `3. 阶段与依赖`
   - Split Task 11 logically into preparation Steps 1-6 and separately approved persistent Steps 7-10.
   - Allowed Task 12, Task 13, and Task 14 non-persistent work to proceed after preparation.
   - Kept Task 11 persistent completion mandatory before P2-04 closure, source-current Compose verification, and the Task 15 completion claim.
3. `Phase 0 / Task 0`
   - Added the checkpoint ledger to Files/Produces.
   - Added a read-only persistent-MySQL `REPORT_VIEWER` prerequisite check and separately approved bounded-DML rule for environments where it is absent.
   - Added ledger initialization/backfill for Task 0 and Task 1 and expanded the Phase 0 audit check.
4. `Phase 4 / Task 11`
   - Added explicit preparation and persistent-stage boundaries.
   - Replaced the incomplete column-only rollback with a separately approved bounded procedure that stops incompatible code, deletes only the two V2 columns and exactly one successful version `2` history row, checks `ROW_COUNT()`, retains baseline version `1`, and verifies schema/history/business row counts.
   - Added the alternative of restoring a verified pre-V2 backup containing migration-history state.
   - Made entity rebuild/deployment part of the gated persistent stage and retained a distinct approval scope for deployment.
5. `Phase 7 / Task 15`
   - Added the checkpoint ledger to final evidence.
   - Replaced recursive root scanning with explicit root/config/SQL-source paths, allowed extensions, and exclusions for real env files, dumps/backups, `.superpowers`, dependencies, outputs, images, and binaries.
   - Restricted all match output to `Path` and `LineNumber` and split scan literals to avoid self-matches.
6. `4. 回滚与兼容策略`
   - Updated the Flyway V2 row to describe separate forward/rollback approvals and history-aware verification.
7. `6. 计划完成门禁`
   - Added complete per-Task checkpoint coverage as a plan-quality gate.

### Phase 0 baseline

1. Added `4. 持久数据库角色前置条件` with the verified `REPORT_VIEWER ACTIVE` result, read-only command, no-write statement, and separately approved backfill rule for other environments.
2. Renumbered later sections and added the persistent checkpoint ledger requirement to `8. 实施检查点`.

### Phase 0 checkpoint ledger

1. Added the append-only record protocol.
2. Backfilled Task 0 as complete with its 164-entry manifest, service/health/Redis evidence, `REPORT_VIEWER ACTIVE`, unverified test boundary, and no-write database state.
3. Backfilled Task 1 with all six implementation/test files plus evidence artifacts, fresh reversible red and green Maven results, frontend `vue-tsc` exit 0, unverified full-suite items, and no database action.
4. Kept Task 1 status as `controller/reviewer decision pending`; neither the plan nor ledger declares Task 1 complete.

## Read-only validation

| Command/check | Result |
|---|---|
| Targeted `Select-String` assertions for checkpoint fields, Task 11 stage/dependency gates, P2-04 gate, rollback approval/history/row-count/baseline rules, allow-listed SQL paths, metadata-only output, and `REPORT_VIEWER ACTIVE` | `ALL_12_REQUIRED_PLAN_ASSERTIONS_PASS` |
| Case-sensitive unfinished-marker scan over the amended plan, baseline, and checkpoint ledger | `NO_UNFINISHED_MARKERS_IN_AMENDED_PLAN_OR_PHASE0_AUDITS` |
| `rg` check for recursive-root `Get-ChildItem` patterns and any `Select-Object` form that includes matching line contents | `NO_RECURSIVE_ROOT_SCAN_AND_NO_MATCHING_LINE_OUTPUT` |
| Executed the amended Task 15 candidate-building and three scan pipelines read-only | 163 candidates; 0 forbidden candidates; output model remained path/line metadata only |
| Targeted heading search across the three amended product documents | Found Global Constraints, dependency graph, Task 0, both Task 11 stages, Task 15, rollback/completion gates, persistent-role baseline, and Task 0/1 ledger records |

The bounded scan currently reports 2 unfinished-marker metadata matches in the pre-existing compliance audit/older plan, 4 known-hardcoding metadata matches in current frontend source, and 24 sensitive-pattern metadata matches requiring later manual review. These are expected pre-remediation inputs for Task 15, not new content introduced by this amendment; no matching line contents were printed by the amended scan.

## Concerns

- Task 1 has implementation and fresh evidence but remains pending controller/reviewer completion judgment, as required.
- The repository root is not a Git work tree, so validation used targeted content assertions and the persistent checkpoint mechanism instead of Git diff/status.
- Task 11 persistent migration, rollback, entity deployment, P2-04 closure, and source-current Compose verification remain gated and were not executed.
- The bounded final scan is functioning but intentionally finds current remediation targets; Task 15 must resolve or explicitly review those metadata hits before final completion.
