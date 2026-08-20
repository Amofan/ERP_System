# Preflight Review

Status: **BLOCKED pending plan corrections**

## Findings

1. **No-Git checkpoints do not satisfy the global per-task requirement.** Global Constraints line 20 requires every task to checkpoint both test evidence and a change list. Task 0 only creates one initial timestamp/size manifest (lines 110-136), and Task 15 creates the next manifest at the very end (lines 1705-1717). Task 1 has test commands but no post-task change manifest or other actual-change record (lines 221-269). Tasks 0 and 1 contain no Git commands and are therefore directly compatible with a non-Git root, but Task 1 cannot meet the stated checkpoint rule as written. Add a deterministic post-task manifest/delta step for every task, preferably with hashes as well as size/time.

2. **The Task 11 approval gate unnecessarily blocks the declared downstream sequence.** The phase graph orders Task 11 before Tasks 12-15 (lines 90-96), while Task 11 explicitly stops before the entity change when persistent-MySQL approval is withheld (lines 1176-1177, 1246-1287). That makes unrelated UI, H2 E2E, and visual work unreachable under the declared dependency chain. Split Task 11 into an ungated migration-preparation task and a gated persistent-migration/entity-deployment task; allow Tasks 12-14 after preparation, while keeping the gated part before source-current Compose verification and final completion.

3. **The Flyway rollback is incomplete.** The rollback SQL only drops the two columns (lines 1197-1203), but a successful V2 row remains in `flyway_schema_history`. After that rollback, Flyway will still regard V2 as applied and will not recreate the columns; validation/runtime can fail. The gated rollback procedure must also restore/repair migration history (or restore the verified backup) and verify schema, history, and row counts.

4. **The final secret scan can disclose secrets.** Task 15 recursively scans every file under `.` and prints complete matching lines (lines 1689-1703). This includes `.env`-style files, the Task 11 database dump `erp-before-v2.sql`, dependency/build directories, and other untracked local material. Replace it with an allow-listed source/config scan that excludes secret files, dumps, dependencies, and build outputs, and reports redacted matches or file/line only.

5. **`REPORT_VIEWER` availability in the persistent Compose database is not established.** Task 4 proves the lookup by inserting the role inside an integration-test transaction (lines 565-589), and Task 13 uses the H2 test profile (lines 1372-1376). The final gate nevertheless requires `REPORT_VIEWER` to be assignable (line 1746). Existing MySQL volumes do not rerun init scripts, so the plan needs a Task 0 read-only presence/permission check and an explicit bounded backfill path if it is absent; otherwise the persistent acceptance condition can fail despite all planned tests passing.

## Verdict

Tasks 0 and 1 are free of direct Git assumptions, but the plan is not execution-ready until the missing no-Git per-task checkpoint and the four downstream safety/dependency issues above are corrected.
