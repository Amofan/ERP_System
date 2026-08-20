# Task 13 Fix Round 1 Independent Review

## Verdicts

### Spec Compliance

**PASS.** The fix round closes all three Important findings and the one Minor evidence finding from the initial review. The updated monitor preserves exact method/path/status response matching while de-duplicating only one network-console message backed by an observed API path/status response. The user flow now proves the complete allowed/denied sidebar set and monitors the reset-password context.

### Task Quality

**CHECKPOINT-READY.** The fixes are narrow, match the initial findings, and introduce no new Critical or Important issue in the supplied final snapshot/diff. The raw cleaned-source 12/12 run is present and its reported source line numbers align with the final spec.

## Initial Finding Closure

1. **Important - broad console suppression: CLOSED.** Each API error response creates a one-use allowance keyed by response pathname and status; a console error is suppressed only when its own location URL and status consume that allowance. The exact response listener still records unexpected API errors, and two matching expected responses make `matches` equal 2 and fail. Because console de-duplication is no longer controlled by `expectedWindow`, the fixed 100 ms wait cannot cause a late expected network-console message to be misclassified. A different path/status has no allowance and remains an issue. References: `E:\erp-houtai-management-system\erp-web\e2e\fixtures\real-api.ts:35-72`, `E:\erp-houtai-management-system\erp-web\e2e\fixtures\real-api.ts:76-86`.

2. **Important - incomplete report-viewer visibility proof: CLOSED.** The report-viewer context now scopes assertions to `.app-sidebar`, proves `首页` and `报表中心` are visible, and explicitly excludes all eight permissioned non-report groups declared by the router. References: `E:\erp-houtai-management-system\erp-web\e2e\real-adapter.spec.ts:577-587`, `E:\erp-houtai-management-system\erp-web\src\router\index.ts:14-24`.

3. **Important - reset context unmonitored: CLOSED.** `resetPage` now attaches its own issue monitor before login and asserts it clean before the context closes. References: `E:\erp-houtai-management-system\erp-web\e2e\real-adapter.spec.ts:605-611`.

4. **Minor - no raw final-source GREEN: CLOSED.** `task-13-controller-green-proof.log` contains a clean 12/12 run with one worker and no investigation diagnostics. Its production/receivable/user line numbers (`484`, `512`, `543`) match the final spec. References: `E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\task-13-controller-green-proof.log:10-29`, `E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\task-13-controller-verification.md:15-35`.

## New Findings

### Critical

None.

### Important

None.

### Minor

None.

## Monitor Reassessment

- The expected response remains exact on method, pathname, and status and must match exactly once.
- An unrelated response on another path/status cannot consume the allowance.
- An unrelated response on the same path/status still produces an `api:` issue when its method/window does not match; an additional matching response increments the expected count and fails.
- The allowance is one-use, so an extra console error for the same key is recorded.
- Network failure console output without an observed response has no allowance and is recorded.
- The 100 ms wait remains a response-count settling delay, but console de-duplication now survives beyond that window. Current Task 13 callers also perform further awaited work before `assertClean`, so no fixed-wait late-console gap is evident from the final code.

## Historical Inventory `+6`

The original extra `+3` trigger remains unreconstructable because the failing run did not capture request-count evidence. This is unchanged and is not a new finding. The retained test still requires exactly one structured stock-in request, exact `+3` response values, the same values after reload and independent GET, the planned `-2`, overdraw immutability, and compensation. Those assertions remain sufficient regression protection for checkpointing; another extra write before completion should fail the test rather than be hidden.

## Evidence Limits

Per instruction, no suite was rerun. The review used the updated package, final no-index diff, post snapshot, controller verification, and raw controller GREEN. Current source SHA-256 values match the supplied `post-task-13` files. The controller-reported `vue-tsc` success was not independently rerun and has no separate raw log in this package, but this does not reopen the original GREEN evidence finding, which concerned the final real-adapter suite.

## Open Counts And Checkpoint Decision

- Critical: **0**
- Important: **0**
- Minor: **0**
- Task 13 may be checkpointed: **Yes**

