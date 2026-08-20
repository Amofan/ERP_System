# Task 13 Independent Review

## Verdicts

### Spec Compliance

**FAIL - changes required.** The seven business families are substantially present, serial execution and H2 isolation are preserved, cleanup is appropriate, and the inventory regression assertions are materially stronger. However, the expected-error monitor is not exact for console failures, the user-role test does not prove that all non-report modules are hidden, and the fresh reset-password context is outside issue monitoring. These are open requirements rather than stylistic preferences.

### Task Quality

**NOT CHECKPOINT-READY.** The implementation is well scoped and the main create/change/reload/error paths are generally meaningful at the UI or API boundary. The remaining Important findings can allow authorization or unexpected-error regressions to pass, so Task 13 should not be checkpointed yet. The historical inventory `+6` observation is not itself a checkpoint blocker; see the dedicated assessment below.

## Findings

### Critical

None.

### Important

1. **The expected-error console allowance is not scoped by method and path.** `monitorUnexpectedIssues` suppresses every `Failed to load resource` console error containing the expected status while a window is open, regardless of the request method or URL. The response listener is exact, but that does not satisfy the separate requirement that unrelated console errors must still fail; for example, an unrelated resource failure with the same status can be hidden during the 100 ms window. Restrict console suppression to the console event attributable to the one matched response, or do not suppress network console noise independently of the exact response match. Reference: `E:\erp-houtai-management-system\erp-web\e2e\fixtures\real-api.ts:40-44`, `E:\erp-houtai-management-system\erp-web\e2e\fixtures\real-api.ts:61-70`.

2. **The new-user assertions do not prove "only Dashboard/reports" visibility.** The test checks that `系统管理` and `销售管理` are absent, but it never excludes `采购管理`, `库存管理`, `生产管理`, `财务管理`, `客户管理`, or `供应商管理`. Because sidebar visibility is permission-driven for every navigation entry, a role-permission regression granting any omitted module would still pass. Assert the complete visible sidebar set, or explicitly assert every non-report permissioned group is absent. References: `E:\erp-houtai-management-system\erp-web\e2e\real-adapter.spec.ts:577-584`, `E:\erp-houtai-management-system\erp-web\src\router\index.ts:14-24`, `E:\erp-houtai-management-system\erp-web\src\components\layout\AppSidebar.vue:20-21`.

3. **The fresh reset-password context is not monitored for unexpected issues.** The admin and original user pages have monitors, but the third context used to prove reset-password login creates `resetPage`, logs in, and closes without attaching `monitorUnexpectedIssues` or asserting it clean. A background dashboard/report API failure, page error, or console error can therefore escape the suite while the narrow navigation assertion still passes. References: `E:\erp-houtai-management-system\erp-web\e2e\real-adapter.spec.ts:543-549`, `E:\erp-houtai-management-system\erp-web\e2e\real-adapter.spec.ts:602-610`.

### Minor

1. **The raw GREEN log is not from the final cleaned source.** The saved log still contains `INVENTORY_*_DIAGNOSTIC` output and reports the pre-cleanup line numbers, while the controller verification says those diagnostics and the direct probe were removed before a subsequent 12/12 run. The cleaned-source pass and typecheck are therefore verifiable only as controller attestations, not from retained raw command output. Preserve the raw final-source output in the evidence package on the next run. References: `E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\task-13-green-proof.log:22-27`, `E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\task-13-controller-verification.md:8-24`.

## Coverage Assessment

- Customer/supplier creation, edit persistence, disable/enable reloads, referenced-delete 409 behavior, dynamic lookup, display-name resolution, and safe deletion are covered.
- Purchase creation, reload, approval, receipt, duplicate-receipt rejection, and unchanged terminal state are covered.
- Inventory `+3/-2`, exact response and reload values, single request body, overdraw rejection/immutability, and compensation are covered. The final compensation assertion proves the planned available-quantity baseline; it does not independently re-read both inventory fields after compensation, but the brief's required observable is available stock.
- Production creation and every requested transition are refreshed and checked against the configured direct/workflow actions; completed state excludes edit, delete, and workflow actions. The illegal-state path is exercised at the UI boundary by absence of illegal actions rather than by forcing an invalid backend transition, which is consistent with Step 4.
- Receivable `0.01`, reload arithmetic, overpayment rejection, and immutability are covered.
- User creation with exactly one role, independent admin/user contexts, old-token 401, re-enable/reset, fresh-context login, and deletion are covered, subject to Important findings 2 and 3.
- Existing six real-adapter flows were retained; the only material adjustment is explicit sales item input. No production source or `data-test.sql` change appears in the supplied diff.

## Historical Inventory `+6`

The exact trigger remains **not verifiable** from the original failing run because that run did not retain request-count evidence. The supplied investigation reasonably narrows the failure class to an extra `+3` write, but it cannot identify whether the trigger was a duplicate browser request or another timing-dependent write in the same H2 process.

The retained final assertions are sufficient to proceed after the Important findings are fixed: they require exactly one `{ itemId: 1, quantity: 3 }` browser request, a 200 response with both quantities increased by exactly 3, the same exact values after reload and an independent GET, the planned `-2`, overdraw immutability, and compensation back to the available-stock baseline. A repeated extra write before test completion should fail one of these checks rather than be absorbed. Continued observation is warranted, but no speculative production change is justified by the available evidence.

## Evidence Limits

Per the Review Contract, no suite was rerun. Current source hashes match the supplied `post-task-13` snapshot, and the review is based on that snapshot, the complete no-index diff, the proof logs, and the controller verification. The final cleaned-source 12/12 and `vue-tsc` results were not independently reproduced, and their raw stdout is not present after cleanup.

## Open Counts And Checkpoint Decision

- Critical: **0**
- Important: **3**
- Minor: **1**
- Task 13 may be checkpointed: **No**

