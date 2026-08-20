# Task 11 Preparation Independent Review

Date: 2026-08-15

## Verdict

`CHANGES_REQUESTED`

## Findings

### Critical

None.

### Important

1. **The fresh Compose-volume seed path still inserts `sales_order_item` rows with the pre-V2 column list.**

   `E:\erp-houtai-management-system\sql\schema.sql:34` now declares `created_at` and `updated_at` as `DATETIME NOT NULL` with no defaults, while `E:\erp-houtai-management-system\sql\data.sql:13` still inserts only `order_id,item_id,quantity,unit_price,discount,amount`. Compose mounts schema before data at `E:\erp-houtai-management-system\docker-compose.yml:14-16`. Consequently the new-volume path has no valid source values for the two required columns; because the statement uses `INSERT IGNORE`, MySQL can downgrade the missing-value error instead of reliably surfacing it, but it still cannot produce the parent-order timestamp equality established by V2. This violates the brief's requirement that a new Compose volume initialize to the Flyway-latest result and risks invalid or missing seeded order-item data.

   The current migration tests do not cover this path. The empty-database case executes V1/V2 and then supplies both timestamps explicitly at `E:\erp-houtai-management-system\erp-server\src\test\java\com\example\erp\migration\FlywayMigrationMySqlTest.java:39-45` and `E:\erp-houtai-management-system\erp-server\src\test\java\com\example\erp\migration\FlywayMigrationMySqlTest.java:146-171`; neither scenario executes `sql/schema.sql` followed by `sql/data.sql`.

   Update `sql/data.sql` so every seeded order item receives meaningful `created_at` and `updated_at` values, preferably derived from its parent `sales_order`, and add disposable-MySQL coverage for the schema-plus-seed initialization path, including row-count and timestamp assertions. This remains preparation work and must not touch the persistent Compose volume.

### Minor

None.

## Required Question Assessment

- **Preparation scope and gate:** Apart from the fresh-volume seed defect above, the source changes conform to Steps 1-6. `SalesOrderItem.java` and `README.md` still match the pre-Task-11 hashes, and no source in the review package implements or claims Steps 7-10.
- **V1 baseline:** `E:\erp-houtai-management-system\erp-server\src\main\resources\db\migration\V1__baseline_schema.sql:1-47` is the pre-Task-11 schema with only the database creation/use prologue removed. It contains schema definitions but no DML, account rows, password values, or credentials. Its `sales_order_item` definition at lines 30-32 correctly omits the V2 columns and supports both tested empty and baseline-on-migrate scenarios.
- **V2 forward SQL:** `E:\erp-houtai-management-system\erp-server\src\main\resources\db\migration\V2__sales_order_item_timestamps.sql:1-13` matches the bounded nullable-add, parent-order backfill, and final `NOT NULL` conversion required by the brief.
- **Migration tests:** The two tests create independent `MySQLContainer` instances at `E:\erp-houtai-management-system\erp-server\src\test\java\com\example\erp\migration\FlywayMigrationMySqlTest.java:28-69`. They materially assert V1/V2 history semantics, baseline version 1 plus one V2 execution, final nullability, exact legacy-row timestamp equality, and `validate()` success. The uncovered schema-plus-seed path is the Important finding above.
- **Migration-off defaults:** Normal application startup is disabled by default at `E:\erp-houtai-management-system\erp-server\src\main\resources\application.yml:11-14`; ordinary H2 tests are explicitly disabled at `E:\erp-houtai-management-system\erp-server\src\test\resources\application.yml:7-8`; normal Compose startup is pinned off at `E:\erp-houtai-management-system\docker-compose.yml:42`.
- **Persistent-boundary safety:** The migration tests bind Flyway directly to the JDBC URL of their disposable container at `E:\erp-houtai-management-system\erp-server\src\test\java\com\example\erp\migration\FlywayMigrationMySqlTest.java:73-78` and `:91-98`. The reviewed changes contain no path that builds or deploys a timestamp-aware `SalesOrderItem`, enables normal Compose Flyway, or targets the persistent MySQL/Redis volumes.
- **Flyway/MySQL warning:** The exact MySQL 8.4 target is declared at `E:\erp-houtai-management-system\erp-server\src\test\java\com\example\erp\migration\FlywayMigrationMySqlTest.java:24`, and the unsupported-version warning is recorded at `E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\task-11-controller-migration.log:54`. I classify this as a preparation-stage concern, not a load-bearing preparation defect: both required scenarios passed twice on the exact engine and validate successfully. It must still be explicitly reassessed before Step 8, either by moving to a Flyway version tested with MySQL 8.4 or by documenting an informed acceptance alongside the existing backup, preflight, and rollback gates.
- **Programmatic Flyway versus dynamic properties:** Direct programmatic construction at `E:\erp-houtai-management-system\erp-server\src\test\java\com\example\erp\migration\FlywayMigrationMySqlTest.java:91-98` is an equivalent and stronger database-isolation mechanism for these migration-semantic tests because the target datasource can only come from the disposable container. It does not violate a required behavior. It does not exercise Spring Boot property binding, but the explicit default-off configuration and the recorded 9/9 H2 regression adequately cover the preparation-stage safety claim; the controlled persistent run remains gated.
- **Sensitive data and scope creep:** V1 contains no seed data or credentials. The hardcoded Testcontainers credential at `E:\erp-houtai-management-system\erp-server\src\test\java\com\example\erp\migration\FlywayMigrationMySqlTest.java:73-78` is disposable test-only material. No new sensitive-data exposure or unrelated source change was found.

## Checkpoint Decision

Task 11 preparation **may not be checkpointed yet** because the Important fresh-volume initialization defect is open. After it is fixed and independently re-reviewed, a checkpoint may record only `Task 11 preparation (Steps 1-6)`. It must not imply completion of Task 11, P2-04, the persistent phase, the entity change, or source-current Compose verification.

## Open Counts

- Critical: 0
- Important: 1
- Minor: 0
