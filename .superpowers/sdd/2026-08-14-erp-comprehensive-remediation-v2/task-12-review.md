# Task 12 Independent Review

**Review date:** 2026-08-15  
**Scope:** Task 12 only; review based on the binding brief, dispatch/package, implementer/controller reports, post snapshot, and complete no-index diff. No test suite, Compose service, MySQL, or Redis was run during this review.

## Verdicts

- **Spec compliance:** PASS WITH MINOR VERIFICATION GAPS. The implementation satisfies the required Header behavior, permission-filtered route search, profile/password/notification boundaries, request-level busy guards, receivable statistics states, and report empty state. Two specified verification dimensions are not fully regression-tested.
- **Task quality:** PASS WITH MINOR FINDINGS. The changes are scoped, reuse existing contracts, add no dependency, and use synchronous guard assignment plus `finally` cleanup. No functional Critical or Important defect was found in the supplied diff.
- **Checkpoint decision:** **YES. Task 12 may be checkpointed.** The open findings are test-depth gaps rather than observed production defects.

## Strengths

- Route definitions are centralized and reused by routing/sidebar; Header search derives from route metadata and filters permission-bearing routes through the current auth store before rendering results.
- Search results expose title, group, and path, navigate through `router.push`, and use an explicit empty result rather than implying backend record search.
- Password change preserves the existing request contract: `request` has base URL `/api`, while the adapter posts `/auth/change-password`, yielding `/api/auth/change-password`; Mock behavior is retained without adding profile editing.
- Save/export guards and record-keyed action guards are assigned before the first await. Delete, status actions, receivable payment, save, export, and password save all clear their busy state in `finally`.
- `action:recordId` keys prevent a request for one row/action from colliding with another row. The corresponding buttons and menu entries derive loading/disabled state from those keys.
- Fake notification counts/content were removed, the profile is summary-only, receivable statistics have a fixed-height skeleton plus retryable error state, and zero report details use the shared `EmptyState`.
- The current workspace versions of all 11 scoped files hash-identically to the supplied post-task snapshot, so the no-index diff is representative of the reviewed source.

## Findings

### Critical

None.

### Important

None.

### Minor

1. **The promised keyboard acceptance matrix is only partially exercised.** The unit test checks all six Header names by CSS attribute, then manually focuses/clicks only the sidebar button; it does not use role/name or Tab traversal for every icon-only control (`E:\erp-houtai-management-system\erp-web\tests\accessibility-and-busy.test.ts:71`). The browser test likewise asserts all names, but keyboard-activates only sidebar, notification, and user-menu paths; it does not activate the search suffix button, full-screen control, or applications control, and only checks logout presence (`E:\erp-houtai-management-system\erp-web\e2e\visual-matrix.spec.ts:128`). The production controls are native buttons and no runtime defect is evident, but Step 1's explicit Tab/Enter/Space proof is incomplete.

2. **Busy-state regression tests cover pending-success deduplication but not failure recovery or cross-row isolation.** Save, delete/status, export, and payment tests resolve their deferred promises and stop after the first request-count assertion (`E:\erp-houtai-management-system\erp-web\tests\accessibility-and-busy.test.ts:146`, `E:\erp-houtai-management-system\erp-web\tests\accessibility-and-busy.test.ts:161`, `E:\erp-houtai-management-system\erp-web\tests\accessibility-and-busy.test.ts:183`). Static inspection confirms `finally` cleanup and record/action keys in `E:\erp-houtai-management-system\erp-web\src\components\common\BusinessTablePage.vue:63`, `E:\erp-houtai-management-system\erp-web\src\components\common\BusinessTablePage.vue:95`, and `E:\erp-houtai-management-system\erp-web\src\components\common\BusinessTablePage.vue:128`, but a rejected request followed by retry, plus simultaneous actions on distinct rows, is not protected by a regression assertion.

## Required Questions

- **Authorized route/menu search:** Yes by code inspection. Router/sidebar share `navigationPages`; Header filters route metadata by permission. The tests do not include a restricted user, so the negative authorization case is statically verified rather than behavior-tested.
- **Accessible and keyboard-operable controls:** Stable Chinese names are present. Native controls and exercised paths work in the supplied tests; the complete keyboard matrix remains the Minor finding above.
- **Synchronous double invocation and cleanup:** Guards are set synchronously before awaiting. All scoped request paths restore through `finally`; no stuck-state path was found.
- **Record-keyed isolation:** The key includes action and record ID. One row cannot block a different row. The same-row More trigger is conservatively disabled while any mutating action on that row is active.
- **Password contract and Mock behavior:** Preserved. No profile-edit contract was invented and no new credential exposure was found in the diff.
- **Skeleton/Error/Empty stability:** Required states are present. Loading skeleton height is fixed and the statistics error is retryable; report details use the shared empty state.
- **Behavioral test quality:** Pending-promise duplicate suppression is tested against adapter call counts. Failure restoration, cross-row isolation, restricted-user search, and the full keyboard matrix are not directly tested.
- **Regression/scope/sensitive data:** No scope creep, dependency addition, misleading notification data, or new sensitive-data exposure was found. The dashboard chart-name assertion change matches the reported current `6m` default but is outside Task 12's core behavior and was not independently runtime-verified here.

## Verification Boundaries

- Controller-reported targeted Vitest 7/7, Mock Playwright 3/3, full Vitest 86/86, type check exit 0, and build exit 0 were treated as evidence claims; the reviewed diff contains tests and implementation consistent with those claims, but this review did not rerun them by contract.
- Real-backend password submission remains browser-unverified. Static inspection confirms the effective URL remains `/api/auth/change-password`.
- The full ten-page visual matrix was not required for Task 12 and remains assigned to Task 14.

## Open Counts

- **Critical:** 0
- **Important:** 0
- **Minor:** 2
- **Total open:** 2
