# ERP Total Plan Current Baseline

**Captured:** 2026-08-28 21:22:06 +08:00
**Source plan:** `docs/superpowers/plans/2026-08-14-erp-comprehensive-remediation-v2.md`
**Purpose:** Record a dated, bounded current baseline for the literal total-plan closure. This document does not alter the historical source-plan checkboxes or claim persistent-write verification.

## Boundary

- All commands below were read-only with respect to persistent services and data. No migration, DDL, DML, backup/restore, volume operation, image build, deployment, browser login, or atomic MySQL regression test was run.
- The manifest recursively covers `docs`, `erp-web`, `erp-server`, and `sql`, plus root `README.md`, `docker-compose.yml`, `.env.example`, and `.gitignore`. It excludes only `node_modules`, `target`, `dist`, `test-results`, `playwright-report`, `artifacts`, `coverage`, `.superpowers`, `backups`, and `dumps`.
- The manifest excludes generated evidence outputs, including itself, this baseline, the scan result, and the final verification report, so generated timestamps and summaries cannot make the source manifest self-referential.

## Capture Table

| Check | Command | Date | Exit | Result | Write boundary |
|---|---|---|---:|---|---|
| Manifest capture | `powershell -NoProfile -ExecutionPolicy Bypass -File docs/audits/2026-08-28-total-plan-current-manifest.ps1` then `Get-FileHash` and line count | 2026-08-28 21:22:06 +08:00 | 0 | 379 entries; SHA-256 `8140FE6F407E2D4681E9BB1E95812D93272ED3F211C2870F424DFAE719CC2643` | Writes only the manifest output; reads source files. |
| Git work-tree check | `git rev-parse --is-inside-work-tree` | 2026-08-28 20:42:35 +08:00 | 0 | `true` | Read-only. |
| Compose service state | `docker compose ps` | 2026-08-28 20:42:35 +08:00 | 0 | backend, frontend, mysql, and redis were Up; backend, mysql, and redis were healthy. | Read-only; no service state change. |
| Backend health | `Invoke-RestMethod http://127.0.0.1:8080/actuator/health` | 2026-08-28 20:42:35 +08:00 | 0 | `UP` | Read-only HTTP GET. |
| Redis health | `docker compose exec -T redis redis-cli ping` | 2026-08-28 20:42:35 +08:00 | 0 | `PONG` | Read-only ping. |
| Report role precondition | Compose MySQL `SELECT role_code,status FROM sys_role WHERE role_code = 'REPORT_VIEWER'` | 2026-08-28 20:42:35 +08:00 | 0 | `REPORT_VIEWER ACTIVE` | SELECT-only query; container credential was not displayed. |
| Bounded scanner | `powershell -NoProfile -ExecutionPolicy Bypass -File docs/audits/2026-08-28-total-plan-scan.ps1` | 2026-08-28 21:04:02 +08:00 | 0 | 8 candidates: 0 confirmed issues, 2 intentional test fixtures, 6 documented local examples, 0 requiring human review. | Reads the manifest and text files; writes only the redacted result artifact. |

## Authority And Provenance

- Report and visual authority: `docs/decisions/2026-08-14-report-and-visual-authority.md`.
- Visual source/crop authority: `docs/audits/visual-baseline-manifest.json`.
- State-matrix source: `docs/audits/2026-08-14-remediation-baseline.md`, section 7.
- Current literal audit: `docs/audits/2026-08-28-total-plan-literal-audit.md`.
- Bounded scan output: `docs/audits/2026-08-28-total-plan-scan-results.md`.
- Scanner classifications and reasons: `docs/audits/2026-08-28-total-plan-scan-allowlist.md`.

## Interpretation

This baseline proves current repository, service-health, role-precondition, and bounded-scan facts only. It does not replace dated historical execution records, does not prove persistent business-write behavior, and does not expand the authorization for any database operation.
