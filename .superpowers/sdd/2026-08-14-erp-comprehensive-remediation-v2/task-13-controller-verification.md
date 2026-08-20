# Task 13 Controller Verification

**Date:** 2026-08-15  
**Result:** PASS

## Controller Cleanup

Before the independent run, the controller removed temporary inventory diagnostics and the extra direct API `+3/-3` probe left by the investigation. The retained regression protection now verifies:

- exactly one structured stock-in request with `{ itemId: 1, quantity: 3 }`;
- an HTTP 200 response whose quantity and available quantity each increase by exactly 3;
- the same exact values after a page reload and independent GET;
- the planned stock-out, overdraw rejection, unchanged error-path quantity, and final compensation back to the H2 baseline.

## Fresh Commands

Run serially from `erp-web` after the final source cleanup:

1. `npx playwright test -c playwright.real.config.ts -g purchase`
   - Exit 0; 1/1 purchase test passed.
   - Verified that an expected duplicate-receive 400 remains clean with response-scoped network-console de-duplication.
2. `npx playwright test -c playwright.real.config.ts -g user`
   - First fix-round run failed at the new `首页` assertion because the unscoped locator matched both sidebar and breadcrumb text.
   - After scoping navigation assertions to `.app-sidebar` buttons, exit 0; 1/1 user test passed.
   - Verified the complete hidden-menu set, old-token 401, and the monitored reset-password context.
3. `npm run test:e2e:real`
   - Exit 0; 12/12 tests passed in 2.0 minutes.
   - Playwright reported one worker; the suite remained serial.
   - The inventory workflow passed with the final structured single-request assertions.
   - Raw final-source output is preserved in `task-13-controller-green-proof.log`.
4. `npx vue-tsc --noEmit -p tsconfig.app.json`
   - Exit 0; no diagnostics.

The PowerShell PTY launch was unavailable with an access-denied process-creation error, so the same commands were executed through `cmd.exe`. This affected only the shell host, not the commands or project configuration.

## Source and Isolation Checks

- Ports 5174 and 18080 were unused after Playwright exited.
- `erp-server/src/test/resources/data-test.sql` retained the exact pre-Task-13 SHA-256: `93769642F606D929E9C3B8EBE6F087147CD47C4BA35FFAD61A76C83DBF76F935`.
- The final spec contains no `console.log`, `DIAGNOSTIC`, direct stock probe, or submitted-input diagnostic remnants.
- `git diff --no-index --check` produced no whitespace-error output for the modified/new source files. Git emitted only the existing Windows LF-to-CRLF working-copy warning.
- The repository root still has no Git metadata; `pre-task-13/`, `post-task-13/`, and `task-13-review-package.diff` are the source comparison.

## Review Fix Round 1

The initial independent review reported Critical 0, Important 3, Minor 1. The final source addresses all four findings:

1. Standard browser network console errors are de-duplicated only when a concrete observed API response with the same path and status created an allowance. Unexpected responses remain recorded by the exact response listener, and network failures without a response remain console issues.
2. The report-viewer context now asserts visible `首页` and `报表中心` sidebar buttons and explicitly excludes all eight other permissioned menu groups.
3. The fresh reset-password context now attaches `monitorUnexpectedIssues` and asserts it clean before closing.
4. The final cleaned-source full run is retained as raw output in `task-13-controller-green-proof.log`.

## Investigation Note

The earlier controller failure observed `availableQuantity = initial + 6`. The original failing run did not record request count, so its exact timing-dependent trigger cannot be reconstructed. Subsequent isolated investigation excluded an input value of 6, per-request backend amplification, and reused H2 state. The final test converts the remaining uncertainty into a regression condition by requiring exactly one stock-in request and exact response/reload values.

## Safety and Remaining Scope

- Only the Playwright-managed Spring Boot `test` profile with in-memory H2 and the Vite real-E2E server were used.
- No Compose command, Docker operation, persistent MySQL/Redis connection, migration, DDL, image rebuild, deployment, or remote-state change was used.
- Persistent Task 11 Steps 7-10 remain approval-gated and were not touched.
