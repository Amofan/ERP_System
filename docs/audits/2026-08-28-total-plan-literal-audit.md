# ERP Total Plan Literal Audit

**Audited:** 2026-08-28
**Source plan:** `docs/superpowers/plans/2026-08-14-erp-comprehensive-remediation-v2.md`
**Scope:** The 16 Tasks and 130 checkbox steps in the source plan, current source, tests, dated audits, and authorized local Compose evidence.
**Safety boundary:** This audit ran no persistent migration, DDL, business DML, backup restore, volume operation, image build, deployment, or `AtomicUpdateMySqlRegressionTest`.

## Reading Rules

The source plan is a historical implementation record. Its `[x]` and `[ ]` states are retained as written and are not used as a current completion percentage.

This audit separates each source-plan checkbox into one of three dispositions:

- **C - current completion:** current implementation plus source/test/runtime evidence satisfies the step's present behavior or acceptance boundary.
- **H - historical process or decision:** a historical RED/TDD step, freeze decision, or append-only checkpoint that cannot and should not be replayed. It is not a feature gap.
- **P - strict partial:** implementation, literal contract, reproducibility, or current evidence remains incomplete. These are the new closure-plan inputs.

The 130-row evidence index remains in `docs/audits/2026-08-27-erp-total-plan-fact-matrix.md:53-182`. The table below supersedes that document's status cells where they conflict with this 2026-08-28 literal audit; it does not modify the 2026-08-14 historical plan.

## Fresh Evidence Used / Pre-Closure Snapshot

| Evidence | Result | Boundary |
|---|---|---|
| Backend ordinary suite | `mvn test`: 146 tests, 0 failures, 0 errors, 8 skipped | Skips are gated specialist tests; this is not a persistent-write result. |
| Disposable Flyway suite | `mvn -Dtest=FlywayMigrationMySqlTest test`: 5 tests, 0 failures/errors/skips | Uses one-off Testcontainers MySQL, not the persistent Compose volume. |
| Frontend unit and build | `npm test`: 19 files, 132 passed; production build succeeded | Existing PURE annotation and chunk-size warnings remain. |
| Browser suites | Mock: 40 passed; isolated-H2 real adapter: 14 passed | The real adapter does not prove persistent Compose business writes. |
| Compose structure smoke | Latest complete suite: 11 passed, 1 failed at first Dashboard login; a later Dashboard-only `--repeat-each=3` run passed 3 times | The full suite is not currently stable evidence. It logs in, updates administrator timestamps, and appends `auth.login`. |
| Read-only persistent recheck | Four Compose services up; backend/MySQL healthy; Actuator `UP`; Redis `PONG`; `FLYWAY_ENABLED=false`; Flyway V1-V4 successful; timestamp columns `DATETIME NOT NULL` | Stable business-table counts remained `sales_order=5`, `sales_order_item=7`, `inventory_item=5`, `product_bom=0`, `product_bom_item=0`. `sys_audit_log` is intentionally mutable. |

## All 130 Step Dispositions / Pre-Closure Snapshot

| Task | Source-plan lines | C - current completion | H - historical process/decision | P - strict partial | Literal conclusion |
|---:|---:|---|---|---|---|
| 0 | 133-209 | 3 | 4-6 | 1, 2, 7 | Current baseline material exists, but the current manifest omits part of the required recursive range and the Task 0 evidence was not regenerated as one bounded snapshot. |
| 1 | 257-296 | 3-5 | 1-2 | None | Shared VO/page mapping behavior is implemented and covered by current green contracts. |
| 2 | 385-426 | 3-6 | 1-2 | None | Dashboard and sales-report public responses are named VOs, not raw Maps. |
| 3 | 512-548 | 3-6 | 1-2 | None | Explicit assemblers, required labels, and sensitive-field exclusion are present. |
| 4 | 623-648 | 4-6 | 1-3 | None | Lookup data, permissions, and parameter binding are implemented. |
| 5 | 702-737 | 4-8 | 1, 3 | 2 | The literal sales-drawer requirement says `customers` plus `products`; code and tests use `customers` plus `finished-products`. |
| 6 | 796-839 | 5-9 | 1-4 | None | Validation, shared state matrix, Mock rules, and production filters are implemented. |
| 7 | 880-913 | 4-8 | 1-3 | None | Shanghai clock/ranges, MoM, rolling points, cache invalidation, and UI display have current regressions. |
| 8 | 976-1013 | 4-5, 7-9 | 1-3, 6 | None | Report contract, SQL pagination, exact export, Mock filtering, UI paging, and empty state are implemented. |
| 9 | 1045-1078 | 5-8 | 1-4 | None | Shared Blob handling, busy guards, and Mock full export are implemented. |
| 10 | 1141-1180 | 4-9 | 1-3 | None | Allow-listed status updates and isolated semantic audit writing are implemented. |
| 11 | 1269-1359 | 1, 4-6 | 2-3 | 7-10 | Current Flyway code/disposable test/schema are verified; original persistent forward/entity/rollback chronology cannot be reconstructed, and the required timestamp-exception wording is absent. |
| 12 | 1387-1420 | 5-8 | 1-4 | None | Header accessibility/search, busy guarding, and loading/empty/error behavior are implemented. |
| 13 | 1449-1485 | 1-9 | None | None | All listed isolated-H2 real-adapter workflow evidence exists; it is correctly limited to H2 scope. |
| 14 | 1585-1673 | 1-9 | None | 10 | Mock pixel matrix remains green, but the latest full Compose structure suite did not exit 0, so current real-data structure acceptance is not stable. |
| 15 | 1697-1850 | 2, 4, 6, 7 | None | 1, 3, 5, 8-12 | Documentation truth, same-run serial evidence, scan reproducibility, current manifest, and final self-review are not all strict-current. |

**Initial pre-closure count:** C = 75, H = 38, P = 17; total = 130. The dated closure follow-up below supersedes this disposition after execution of the closure plan.

## Strict Gaps And Their Evidence / Pre-Closure Snapshot

### 1. Task 0 Steps 1, 2, and 7: Current baseline is not equivalent to the literal Task 0 range

`docs/audits/2026-08-27-erp-total-plan-current-file-manifest.txt` is limited to `docs`, `erp-server/src`, `erp-web/src`, `erp-web/e2e`, and `sql`. It does not contain `erp-web/tests/dashboard.test.ts`, even though source Task 0 requires recursive collection from `docs`, `erp-web`, `erp-server`, and `sql` while excluding only generated/dependency material. The current manifest therefore cannot be called a literal current replacement for Task 0 Step 1. The current service, role, and scan facts also were not recorded as one bounded baseline command set.

### 2. Task 5 Step 2: Sales lookup contract differs from the source-plan wording

The source plan requires opening a new sales order to load `customers` and `products`. `erp-web/src/components/common/RecordDrawer.vue:176` loads `customers` and `finished-products`; `erp-web/tests/record-drawer.test.ts:42` asserts the same behavior. Restricting sales lines to finished goods is a credible domain rule, but it is a narrower contract and has not been formally approved as a source-plan deviation.

### 3. Task 11 Steps 7-10: Current safety evidence is stronger than the old record, but not a literal reconstruction

The current source has V1-V4, `FlywayMigrationMySqlTest` passes in disposable MySQL, and the read-only persistent state has V1-V4 with `sales_order_item.created_at` and `updated_at` both non-null timestamps. The 2026-08-28 isolated forward/bounded rollback/restore rehearsal and persistent V4 no-op startup add reproducible current safety evidence.

That does not recreate the original persistent V2 console chronology or prove the exact historical entity-image ordering required by Steps 7-9. More directly, Step 10 requires README and the 42-chapter audit to state that `inventory_transaction` and `sys_audit_log` are append-only records with only `created_at`, while `sales_order_item` is update/rebuildable and therefore has both timestamps. The schema has this shape (`V1__baseline_schema.sql:42-46` and `sql/schema.sql:51-55`), but the required explanation is absent from both documents.

### 4. Task 14 Step 10 and Task 15 Step 5: Latest full Compose browser evidence is flaky

`erp-web/e2e/compose-smoke.spec.ts:19-26` clicks Login and immediately applies the default five-second `toHaveURL` assertion. Axios is configured with a 15-second request timeout. The latest full Compose suite has a first Dashboard login run that remained on `/login` with its submit button still loading; the subsequent Dashboard-only three repeats passed. That evidence is insufficient to mark the complete Compose suite stable. The test must await the actual login response, assert its HTTP status, align navigation waiting with the request bound, and then pass repeated plus full-suite validation.

### 5. Task 15 Steps 1 and 8-12: Documents and scan results do not provide one current, internally consistent truth source

The historical 2026-08-15 manifest has 282 entries and records the former `E:\\erp-houtai-management-system` workspace. It cannot stand as the current final manifest. A newer 310-entry manifest exists but is incomplete for Task 0's literal range.

The 42-chapter audit and verification report retain dated `FULL_ENVIRONMENT_VERIFIED` text as well as later partial-evidence language. Without an explicit canonical-current pointer and historical-snapshot labels, a reader can draw conflicting present-tense conclusions. The original placeholder scan is also not reproducible: the prior gap-closure plan's own literal pattern definition matches once, and the secret-signature scan yields candidates needing structured classification. A current scan must report paths/line numbers and an explicit allowlist or unresolved-review count; it must not claim zero by hiding candidates.

### 6. Task 15 Step 3: Persistent atomic regression remains approval-gated in this execution window

The historical 2026-08-27 transactional `AtomicUpdateMySqlRegressionTest` result is useful evidence, but the test writes to persistent MySQL before rollback. It was deliberately not rerun during this audit because a per-run approval gate remains required. The disposable Flyway run is current and passed; the atomic test cannot be labelled a current non-skipped result until a separately described and approved execution occurs.

## Non-Gaps Worth Keeping Explicit

- Task 14's Mock visual result is fixed-threshold pixel evidence. Compose structure checks are dynamic-data structure evidence, not a real-data pixel baseline. The source plan asks structure checks for Task 14 Step 10, so do not silently enlarge that requirement.
- Task 13 is accepted only as isolated-H2 real-adapter workflow coverage, not evidence of persistent Compose business writes.
- Chapter 31's missing automatic sales-to-receivable, purchase-to-inventory, and production-to-inventory linkage remains an explicit product decision rather than a defect introduced by this audit.

## Initial Verdict / Pre-Closure Snapshot

At the time of this initial audit, the ERP business implementation was substantially present: Tasks 1-4, 6-10, 12-13, and Task 14's Mock matrix had no newly found functional gap. The historical total plan was **not strictly complete** because 17 of 130 steps remained partial under their literal text or current-evidence requirement. The executable closure work was defined in `docs/superpowers/plans/2026-08-28-literal-total-plan-closure.md`.

## Closure Follow-up / 2026-08-28

The closure follow-up records the completed current manifest, the approved
finished-products sales-order contract, the timestamp/documentation correction,
the reproducible Flyway safety path, and the stabilized Compose login acceptance.
Its command-level results are recorded in
`docs/audits/2026-08-28-literal-total-plan-verification.md`.

For the current literal disposition, the 130 source-plan steps classify as
**C = 88**, **H = 41**, and **P = 1**. The sole strict partial is **Task 15,
Step 3**: `AtomicUpdateMySqlRegressionTest` was not rerun in this execution
window because its transactional persistent-MySQL writes require separate
current-turn authorization. This is an approval boundary, not an implementation
failure.

This dated follow-up does not rewrite the 2026-08-14 plan's historical
checkboxes or any older execution result. The current fact matrix and final
current manifest remain the evidence of record for source/configuration
inventory; if a count or assertion here conflicts with those current artifacts,
their current evidence controls the classification.
