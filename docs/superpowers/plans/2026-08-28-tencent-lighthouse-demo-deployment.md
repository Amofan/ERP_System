# Tencent Lighthouse Demo Deployment Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use `superpowers:subagent-driven-development` (recommended) or `superpowers:executing-plans` to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Deploy the current ERP to a Tencent Lighthouse demo server through a controlled local-data migration, without exposing internal data services or relying on a public default administrator password.

**Architecture:** Build the Spring Boot and Vue/Nginx images on the local Docker host, apply a release tag, and upload one immutable image archive to the 2 GB Lighthouse instance. The remote Compose stack uses internal MySQL and Redis volumes, proxies browser `/api` requests through the frontend container, and keeps the HTTP host mapping on loopback until a tunnel-based password change succeeds.

**Tech Stack:** Docker Compose, MySQL 8.4, Redis 7.4, Nginx, Spring Boot 3.5, Vue 3, PowerShell, OpenSSH.

## Global Constraints

- This is an HTTP demo without a domain; do not imply HTTPS is enabled.
- Do not expose MySQL `3306`, Redis `6379`, backend `8080`, or frontend development `5173` publicly.
- Keep `FLYWAY_ENABLED=false` on the remote runtime; the migration source contains the existing Flyway history.
- Do not export, upload, import, restore, delete volumes, change the security group, or expose public HTTP without a separate explicit approval for the remote/persistent action.
- Do not place real passwords, JWT values, private keys, server IPs, or database dumps in Git or chat.
- Do not use `docker compose down -v` for this deployment.

---

### Task 1: Add Isolated Demo Runtime Configuration

**Files:**
- Create: `deploy/tencent-lighthouse/docker-compose.demo.yml`
- Create: `deploy/tencent-lighthouse/.env.example`
- Create: `deploy/tencent-lighthouse/README.md`
- Modify: `.gitignore`
- Modify: `erp-web/nginx.conf`

**Interfaces:**
- Consumes a server-only `.env` file containing `APP_IMAGE_TAG`, database credentials, Redis credentials, JWT secret, migration-source administrator password, and public host.
- Produces an internal MySQL/Redis/backend network and one configurable frontend HTTP binding.

- [x] Add the Compose stack with health checks, restart policy, log rotation, memory/CPU caps, Redis authentication, and no MySQL/Redis/backend host ports.
- [x] Require every production credential through Compose interpolation and keep the real `.env` ignored.
- [x] Add `/healthz`, proxy timeouts, and response headers to the frontend Nginx server.
- [x] Run `docker compose --env-file deploy/tencent-lighthouse/.env.example -f deploy/tencent-lighthouse/docker-compose.demo.yml config -q` and expect exit code `0`.

### Task 2: Package Release Images Locally

**Files:**
- Create: `deploy/tencent-lighthouse/package-images.ps1`
- Modify: `erp-web/.dockerignore`
- Modify: `erp-server/.dockerignore`

**Interfaces:**
- Consumes a caller-supplied release tag matching `^[A-Za-z0-9][A-Za-z0-9._-]{0,63}$`.
- Produces `erp-demo-backend:<tag>`, `erp-demo-frontend:<tag>`, `erp-demo-images-<tag>.tar`, and a SHA-256 sidecar.

- [ ] Build the backend image from `erp-server` and the frontend image from `erp-web` with the same release tag.
- [x] Exclude `.env` files and generated directories from Docker build contexts.
- [ ] Save both images into one ignored archive and write a SHA-256 sidecar.
- [ ] Run the packaging script with a dated test tag, inspect the two image names, and verify the sidecar checksum.

### Task 3: Create And Verify The Migration Source

**Files:**
- Create: `deploy/tencent-lighthouse/backups/erp-<timestamp>.sql.gz` during the approved migration run only.
- Create: `deploy/tencent-lighthouse/backups/erp-<timestamp>.sha256` during the approved migration run only.

**Interfaces:**
- Consumes the current local Compose MySQL data and its Flyway V1-V4 history.
- Produces a single logical dump that contains schema, data, routines, triggers, events, and `flyway_schema_history`.

- [ ] After approval, run `mysqldump` with `--single-transaction --routines --events --triggers --set-gtid-purged=OFF --no-tablespaces --databases erp` against the intended local Compose MySQL.
- [ ] Compute SHA-256, record MySQL version and selected business-table row counts without printing data contents.
- [ ] Import the dump into an isolated disposable MySQL container and verify V1-V4 history plus selected row counts before it is uploaded.
- [ ] Stop and report rather than uploading if the isolated import differs from the source validation.

### Task 4: Provision The Remote Demo Runtime

**Files:**
- Create: `/opt/erp-demo/.env` on the Lighthouse server during the approved remote run.
- Create: `/opt/erp-demo/releases/<tag>/` on the Lighthouse server during the approved remote run.

**Interfaces:**
- Consumes the verified image archive, checksum, Compose file, completed server-only `.env`, and verified logical dump.
- Produces remote Docker images, empty named MySQL/Redis volumes, and an imported ERP database.

- [ ] After approval, verify SSH host identity, Ubuntu/Docker/Compose versions, available disk/RAM, and the server time before copying any artifact.
- [ ] Upload the archive, checksum, Compose file, `.env`, and dump over SSH; verify both SHA-256 values on the server.
- [ ] Load the application images; start only `mysql` and `redis`; wait until their health checks pass.
- [ ] Import the dump into the empty remote MySQL volume; verify charset, Flyway V1-V4 history, selected row counts, and Redis authentication.
- [ ] Start `backend` and `frontend` with the loopback binding; verify container health and `/healthz` through SSH.

### Task 5: Change The Migrated Administrator Password And Expose The Demo

**Files:**
- Modify: `/opt/erp-demo/.env` on the Lighthouse server during the approved remote run.
- Modify: Lighthouse security-group rules during the approved remote run.

**Interfaces:**
- Consumes the loopback-only frontend and the known current migrated administrator password.
- Produces a changed administrator password and a public HTTP-only demo endpoint.

- [ ] Create `ssh -L 18080:127.0.0.1:80 <ubuntu-user>@<server-host>` from the administrator workstation.
- [ ] Log in through `http://localhost:18080`, change the administrator password, and confirm the UI/API path and export operation work.
- [ ] Change only `HTTP_BIND_ADDRESS` from `127.0.0.1` to `0.0.0.0`, recreate only `frontend`, and verify it becomes healthy.
- [ ] Allow inbound TCP `80` and limit TCP `22` to the administrator source IP; leave `3306`, `6379`, `8080`, and `5173` closed.
- [ ] Verify browser access by public IP, then retain the image tag, dump checksum, and remote pre-import backup metadata as the rollback record.

### Task 6: Handle Failure Without Destructive Rollback

**Files:**
- Modify: `/opt/erp-demo/.env` only when selecting an earlier `APP_IMAGE_TAG`.
- Create: a timestamped remote pre-import logical backup before any later re-import.

**Interfaces:**
- Consumes the previous image tag and the verified pre-import database backup.
- Produces an application-only rollback or a controlled data restore.

- [ ] For an application failure, select the previous `APP_IMAGE_TAG` and recreate only `backend` and `frontend`.
- [ ] For a database import failure, stop only `backend` and `frontend`, restore the verified pre-import logical backup, and validate Flyway history plus selected row counts before restart.
- [ ] Record the failed image tag and restore checksum; do not remove named volumes or use `docker compose down -v`.
