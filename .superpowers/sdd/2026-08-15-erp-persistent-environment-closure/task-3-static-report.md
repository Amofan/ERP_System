# Task 3 Static V2 Impact Report

Date: 2026-08-15 (Asia/Shanghai)

## Scope and execution boundary

This is a static, source-only assessment. It read `docker-compose.yml`,
`erp-server/src/main/resources/db/migration/V1__baseline_schema.sql`,
`erp-server/src/main/resources/db/migration/V2__sales_order_item_timestamps.sql`,
and the Compose initialization SQL files. It did not contact Docker, MySQL, a
remote service, or a persistent volume. No backup, migration, DDL, DML, Docker
start/rebuild, or remote operation was performed.

Task 0 recorded the Docker daemon as unavailable on 2026-08-15. Therefore,
all findings below are conditional on source code and must be confirmed by the
approved read-only persistent-database checks in Task 3 before any write path.

## Static deployment topology

- Compose defines MySQL `8.4`, published only as `127.0.0.1:3306`, with the
  named volume `mysql_data_utf8` mounted at `/var/lib/mysql`.
- The initial database scripts are mounted read-only in the MySQL entrypoint
  directory in this order: `01-schema.sql`, `02-permission.sql`, and
  `03-data.sql`.
- The default backend environment sets `FLYWAY_ENABLED=false`. A normal
  Compose start does not apply V2 through Flyway.
- Because MySQL data is persisted in `mysql_data_utf8`, changes to the mounted
  initialization scripts alone are not evidence that an existing volume has
  received their newer schema. The actual persistent state must be classified
  from `information_schema` and `flyway_schema_history`.

## V2 operation and expected data effect

V2 performs these ordered, state-changing actions against `sales_order_item`:

1. Add nullable `created_at` and `updated_at` `DATETIME` columns after
   `amount`.
2. Backfill both columns from the matching parent `sales_order` row using
   `sales_order_item.order_id = sales_order.id`, but only where either item
   timestamp is null.
3. Change both columns to `DATETIME NOT NULL`.

The V1 migration establishes `sales_order.created_at` and
`sales_order.updated_at` as `NOT NULL`, and `sales_order_item.order_id` has a
foreign key to `sales_order(id)`. Under a consistent V1 schema, the backfill
has a parent timestamp source for every item. The current Compose
`sql/schema.sql` already includes both item timestamp columns as `NOT NULL`,
and `sql/data.sql` explicitly seeds them from the parent order values. This
means a persistent database may legitimately be schema-ahead of Flyway history
rather than safely eligible to rerun V2.

## Risk and approval impact

| Area | Static assessment | Required control |
|---|---|---|
| Non-idempotent DDL | The two `ADD COLUMN` statements have no existence guards. Reapplying V2 where either column exists can fail before completing the migration. | Read columns and Flyway history first; classify state; never manually replay V2 against an unknown state. |
| Auto-commit / rollback | MySQL DDL is not an atomic application transaction. A failure after either `ALTER TABLE` can leave partial schema changes. | Gate D, a verified pre-change backup, a maintenance window, and an explicit stop/restore decision are required. |
| Backfill completeness | The `UPDATE ... JOIN` writes every item whose timestamps are null, based on its parent order. It cannot repair an orphaned item or a null parent timestamp if referential/schema integrity has already drifted. | Before DDL, read item count and null/orphan counts; after migration, verify both columns are `DATETIME NOT NULL` and null count is zero. |
| Lock and duration | The `UPDATE` can lock affected rows. The `ALTER TABLE` implementation and lock duration depend on the live MySQL 8.4 table state, indexes, row count, concurrent traffic, and server capabilities; this cannot be established statically. | Obtain current item count and a maintenance window under Gate D; stop on lock-risk or timeout evidence rather than escalating automatically. |
| Compose mismatch | Fresh initialization SQL already has the columns, while existing `mysql_data_utf8` may retain V1. Default Compose has Flyway disabled. | Do not use a successful source build or fresh container as evidence of persistent migration success. |
| History mismatch | Existing columns with absent Flyway history indicate `SCHEMA_AHEAD_NO_HISTORY`, not permission to execute V2 again. | With Gate D, use the plan's Flyway baseline-version-2 path only after the read-only classification confirms it. |

## Required live state classification

No live classification was performed. The approved Gate B read-only preflight
must establish the following before Gate D is considered:

| State | Required observed condition | Write-path decision |
|---|---|---|
| `LEGACY_V1` | Both item timestamp columns absent; Flyway history absent or only has a successful V1 baseline. | V2 may be considered only after Gate D backup and maintenance approval. |
| `SCHEMA_AHEAD_NO_HISTORY` | Both columns are `DATETIME NOT NULL`, no timestamp nulls, and Flyway history is absent. | Do not execute V2; use the separately approved baseline-version-2 alignment path. |
| `V2_VERIFIED` | Successful V2 history plus both correct non-null columns and no null values. | No migration; read-only verification only. |
| `INCONSISTENT` | One column only, nullable columns, null values, failed V2, or history/schema disagreement. | Blocked; no automatic repair, migration replay, or rollback DDL. |

## Approval and blockers

- Gate B is required for the live read-only schema/history and role checks.
- Gate D is required for the backup and every V2/baseline DDL or data write.
- Gate E is additionally required if a temporary backend recreation is used to
  enable Flyway.
- Docker access is currently unavailable according to Task 0, so even an
  approved read-only preflight cannot run until the daemon is available.

Status: `BLOCKED` for dynamic Task 3 execution; static risk and impact preview
completed. No persistent data or container state was changed.
