# Task 5 Static Readiness Report

Date: 2026-08-15 (Asia/Shanghai)
Scope: static review only. No container was started, rebuilt, stopped, inspected through the daemon, or otherwise modified.

## Status

`BLOCKED_BEFORE_EXECUTION`

The Compose source, Playwright Compose configuration, and smoke spec are mutually aligned for a real-API browser run:

- `docker-compose.yml` publishes frontend at `127.0.0.1:5173`, backend at `127.0.0.1:8080`, MySQL at `127.0.0.1:3306`, and Redis at `127.0.0.1:6379`.
- Frontend is built with `VITE_USE_MOCK=false`; Nginx proxies `/api/` to `backend:8080/api/`, matching the frontend Axios base URL `/api`.
- `playwright.compose.config.ts` targets `http://127.0.0.1:5173`, selects only `compose-smoke.spec.ts`, and forces one Chromium/Chrome worker (`fullyParallel: false`, `workers: 1`).
- The smoke spec logs in using the seeded development account, then checks 10 routes at `1600x900`, `1920x1080`, and `390x844`, while failing on browser console errors, page errors, API responses at or above 400, horizontal overflow, local layout clipping, and blank chart canvases.

## Exact Preconditions

1. Gate E must be explicitly approved for `docker compose up --build -d --wait`, service health checks, and the Compose Playwright test. This action can replace existing containers and rebuild local images while retaining named volumes.
2. Task 4 must have a successful terminal state: `LEGACY_V1 -> V2`, `SCHEMA_AHEAD_NO_HISTORY -> baseline 2`, or existing `V2_VERIFIED`. There is no Task 4 evidence log in the workspace, so this prerequisite is currently unproven.
3. Docker Desktop / Docker Engine must be running and reachable. Task 0 recorded that the Linux engine named pipe was unavailable; this has not been rechecked during this static task.
4. The host ports `127.0.0.1:3306`, `6379`, `8080`, and `5173` must be usable by the Compose project or already belong to the target Compose stack. Port conflicts must be investigated before `up`.
5. `erp-web` dependencies must be installed and the host must have the Playwright-configured `chrome` channel available. The configuration specifies `channel: 'chrome'`, not Playwright's bundled Chromium.
6. The MySQL named volume must be an approved target. The image initialization SQL only runs for a newly created database volume; an existing volume's schema and seed-account state must already meet the Task 4 prerequisite.
7. Before any service operation, capture the Task 0-compatible service baseline so only services newly started in this run can be stopped afterward. Existing containers cannot be restored to their old identities after `up --build`.

## Expected Commands

Run only after the preceding prerequisites have been satisfied and recorded:

```powershell
git status --short
docker compose -f docker-compose.yml up --build -d --wait --wait-timeout 240
docker compose -f docker-compose.yml ps
Invoke-WebRequest http://127.0.0.1:8080/actuator/health -UseBasicParsing | Select-Object StatusCode
docker compose -f docker-compose.yml exec -T redis redis-cli ping
Push-Location erp-web
try {
  npm run test:e2e:compose
  if ($LASTEXITCODE -ne 0) { throw 'Compose E2E failed' }
} finally {
  Pop-Location
}
```

Expected success evidence: backend health HTTP `200`, Redis `PONG`, MySQL and Redis healthy, backend healthy, frontend running, and one passing Compose smoke test. Failure screenshots and traces are expected under `erp-web/test-results/compose-smoke`; the spec also writes the three current-run screenshots under `erp-web/artifacts`.

## Risks And Source/Config Gaps

- **Blocking: Docker unavailable in the recorded baseline.** No Compose operation can be attempted until the engine is running; do not treat the earlier static `docker compose config` success as daemon availability.
- **Blocking: Task 4 terminal database state is not evidenced.** Task 5 must not rebuild the source-current stack until the persistent V2/history state is known safe under the plan's sequencing rule.
- **Gate status unresolved.** Task 0 says Gate E was `not approved`; the current user continuation must be interpreted and recorded by the coordinating agent before running the state-changing command.
- **Frontend has no Compose healthcheck.** `docker compose up --wait` can establish only that the frontend container started; it cannot establish that Nginx serves the current build. The Playwright navigation is the effective frontend readiness check. A direct `Invoke-WebRequest http://127.0.0.1:5173/` would provide earlier diagnostic evidence but is not currently listed in Task 5.
- **No `webServer` lifecycle in the Compose Playwright config.** This is intentional for a persistent stack, but means the test will fail immediately if Compose is not ready. The required `up --wait` and explicit backend/Redis checks must remain ordered before the test.
- **Smoke test assumes stable seed data and account state.** It requires the seeded administrator to authenticate with the documented development credential and display the seeded real name. A persisted volume with changed credentials, a forced password-change setting, or missing data will block the test even if containers are healthy.
- **Smoke coverage is navigational and visual, not a mutation-isolated regression suite.** It detects API errors at or above 400 during route loading but does not independently assert database migrations, data integrity, or write workflows. Task 2--4 remain necessary evidence.
- **Workspace is not a Git checkout.** `git status --short` and source revision identification cannot run here. Task 5 should record that fact and use file timestamps plus manifests as prescribed instead of claiming a commit-based source identity.
- **Existing artifacts are not current-run evidence.** The pre-existing `erp-web/artifacts/compose-*.png` files must not be used to prove this execution; retain only outputs written by the new Playwright run with its associated command result.

## Stop Conditions

Stop Task 5 without retry-based workarounds if the daemon stays unavailable, Task 4 state cannot be proven, Compose build/health fails, backend health is non-200, Redis is not `PONG`, or the smoke test fails. Preserve logs, failure screenshots, and trace paths; do not delete volumes, use `docker compose down -v`, or switch to old images to mask a failure.
