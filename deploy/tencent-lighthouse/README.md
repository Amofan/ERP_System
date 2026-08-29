# Tencent Lighthouse Demo Deployment

This package deploys the existing ERP as an HTTP demo without a domain. It keeps MySQL, Redis, and the Spring Boot backend inside the Docker network. The only host mapping is the frontend container, and it defaults to `127.0.0.1:80` until the administrator password has been changed through an SSH tunnel.

## Files

- `docker-compose.demo.yml`: server-side runtime stack. It does not run the local initialization SQL and it does not enable Flyway.
- `.env.example`: variable schema only. Copy it to `.env` on the server, fill it locally on the server, and set mode `600`.
- `package-images.ps1`: builds locally, tags both application images with one release tag, saves them to a tar archive, and writes its SHA-256 sidecar.

## Deployment Gate

The following actions change persistent or remote state and require explicit approval for the current run: local database export, transfer of the dump, creation of remote Docker volumes, importing the dump, changing the Lighthouse security group, and exposing HTTP publicly. Do not run `docker compose down -v` or delete either named volume.

Before approval, confirm all four conditions:

1. A Lighthouse snapshot exists and is in the normal state.
2. SSH public-key login works for the Ubuntu account.
3. The local ERP Compose database is healthy and is the intended migration source.
4. The local administrator password is known, because the first tunnel login must change it before public exposure.

## Build The Immutable Application Images

Run locally from the repository root. This step only builds images and creates a local archive; it does not change the database or the remote server.

```powershell
.\deploy\tencent-lighthouse\package-images.ps1 -ReleaseTag 2026.08.29-demo.1
```

The archive and checksum are written below `deploy/tencent-lighthouse/artifacts/`, which is ignored by Git.

## Prepare The Server And Secrets

On the server, create `/opt/erp-demo`, upload the image archive, checksum, compose file, and the completed `.env` file. Keep the real `.env` readable only by the deployment user. Generate the MySQL, Redis, and JWT values on the server with `openssl rand -base64 48`; do not paste those values into chat or source control.

Set these values in `.env`:

- `APP_IMAGE_TAG`: exactly the tag used by `package-images.ps1`.
- `HTTP_BIND_ADDRESS=127.0.0.1` during the password-change phase.
- `PUBLIC_HOST`: the server's public IP for this no-domain demo.
- `INITIAL_PASSWORD`: the current password of the migrated `admin` account. It is used only to require a password change after login.

## Controlled Data Migration

Use a newly generated logical export, not any historical backup or the `recent-virtual-data` SQL file. The export must include `erp`, its schema, business rows, `flyway_schema_history`, triggers, routines, and events. Record its SHA-256 before transfer.

The approved sequence is:

1. Start only remote `mysql` and `redis`, wait for both health checks, and create a timestamped server-side pre-import backup path.
2. Verify the uploaded dump SHA-256 before import.
3. Import the dump into the empty remote MySQL volume.
4. Verify MySQL version, charset, Flyway V1-V4 history, selected business-table row counts, Redis `PONG`, and the backend health endpoint.
5. Start `backend` and `frontend` with `FLYWAY_ENABLED=false`.

Do not mount `sql/schema.sql`, `sql/permission.sql`, or `sql/data.sql` into this stack. A full local dump already contains schema and data; mixing initialization data with it can cause conflicts or misleading seed records.

## First Login Through SSH Tunnel

Keep `HTTP_BIND_ADDRESS=127.0.0.1`. On the local machine, create a tunnel to the server:

```powershell
ssh -L 18080:127.0.0.1:80 <ubuntu-user>@<server-host>
```

Open `http://localhost:18080`, sign in with the migrated administrator account, and change the password immediately. Confirm that the frontend, `/api` requests, and export function work through the tunnel.

## Public Demo Exposure

Only after the password change and the above verification succeed:

1. Change `HTTP_BIND_ADDRESS` to `0.0.0.0` in the server `.env`.
2. Recreate only the `frontend` service with the same compose file.
3. In the Lighthouse security group, allow TCP `80`; restrict SSH TCP `22` to the administrator's source IP.
4. Keep TCP `3306`, `6379`, `8080`, and `5173` closed.

Without a domain, this demo remains HTTP only. Add a domain, ICP filing as applicable, and HTTPS before treating it as a long-lived public service.

## Rollback

- Application failure: set `APP_IMAGE_TAG` back to the previous known-good tag and recreate `backend` and `frontend` only.
- Data import failure: stop `backend` and `frontend`, restore the verified pre-import logical backup into the remote MySQL volume, then verify Flyway history and key row counts before restarting.
- Do not use `down -v`, `docker volume rm`, or `rollback-recent-virtual-data-2026-08.sql` as a deployment rollback.
