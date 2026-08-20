# Task 11 Preparation Implementation Report

## Status

`DONE_WITH_CONCERNS`

Task 11 preparation Steps 1-6 are implemented and verified. The persistent phase (Steps 7-10), `P2-04`, the `SalesOrderItem` entity change, and source-current Compose verification remain intentionally incomplete and require a separate approval gate.

## Changed Files

- `erp-server/pom.xml`
  - Added Boot-managed `org.flywaydb:flyway-core` and `org.flywaydb:flyway-mysql`.
  - Added Boot-managed test-scope `org.testcontainers:mysql`.
- `erp-server/src/main/resources/application.yml`
  - Added `spring.flyway.enabled=${FLYWAY_ENABLED:false}`.
  - Added `baseline-on-migrate: true` and `baseline-version: 1`.
- `erp-server/src/test/resources/application.yml`
  - Explicitly disables Flyway for ordinary H2 tests.
- `erp-server/src/main/resources/db/migration/V1__baseline_schema.sql`
  - Captures the exact pre-Task-11 schema body without database creation/use statements, data, or development account credentials.
  - `sales_order_item` intentionally has no timestamp columns.
- `erp-server/src/main/resources/db/migration/V2__sales_order_item_timestamps.sql`
  - Uses the brief's exact nullable-add, order-timestamp backfill, and NOT NULL conversion sequence.
  - Adds no defaults or triggers.
- `erp-server/src/test/java/com/example/erp/migration/FlywayMigrationMySqlTest.java`
  - Covers two independent disposable MySQL 8.4 containers: empty V1-to-V2 migration and non-empty baseline-1-to-V2 migration.
- `sql/schema.sql`
  - Updated to the post-V2 final shape only after the first disposable-MySQL GREEN run succeeded.
- `docker-compose.yml`
  - Added literal backend `FLYWAY_ENABLED: "false"`; normal Compose startup cannot opt into migration through `.env`.
- `.env.example`
  - Documents the default-disabled Flyway switch and controlled-run intent.
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-11-red-proof.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-11-green-proof.log`

`erp-server/src/main/java/com/example/erp/sales/entity/SalesOrderItem.java` and `README.md` were not modified.

## TDD Evidence

### RED

Command:

```powershell
cd erp-server
mvn -Dtest=FlywayMigrationMySqlTest test
```

Exact result: exit code `1`; tests run `2`, failures `2`, errors `0`, skipped `0`. Both scenarios failed before any container start with the expected assertion `V1 baseline migration must exist`, proving the migration resources were absent. Transcript: `task-11-red-proof.log`.

An earlier environment precheck reached Testcontainers before the resource assertion and found Docker Desktop stopped. It was not retained as the RED proof. The final RED transcript is the expected feature-missing failure above.

### GREEN

Final command after all preparation changes, including `sql/schema.sql`:

```powershell
cd erp-server
mvn -Dtest=FlywayMigrationMySqlTest test
```

Exact result: exit code `0`; tests run `2`, failures `0`, errors `0`, skipped `0`; Maven `BUILD SUCCESS` in `40.004 s`. Transcript: `task-11-green-proof.log`.

- Empty database: Flyway validated two migrations, applied V1 then V2, reached version 2, verified both timestamp columns are NOT NULL, inserted a timestamped order item, and `flyway.validate()` succeeded.
- Historical non-empty database: the test loaded V1 directly without `flyway_schema_history`, inserted a legacy timestamp-less order item, baselined version 1, applied exactly one SQL migration (V2), verified baseline 1 plus successful V2 history rows, and verified the old item inherited its parent order's exact created/updated timestamps.

## Dependency Evidence

Command:

```powershell
cd erp-server
mvn dependency:tree "-Dincludes=org.flywaydb:*,org.testcontainers:mysql"
```

Result: exit code `0`, resolving `flyway-core:11.7.2`, `flyway-mysql:11.7.2`, and test-scope `testcontainers:mysql:1.21.4` through Spring Boot dependency management.

## Disposable-Container Evidence

- Docker Desktop was started only to provide the local engine required by Testcontainers.
- The GREEN transcript shows two distinct MySQL 8.4 containers and two independent ephemeral JDBC ports.
- Both containers were owned by `try`-with-resources and Testcontainers/Ryuk cleanup.
- A post-test read-only Docker check reported `0` running containers with `org.testcontainers=true`.
- A read-only Compose-label check reported no running containers for project `erp-houtai-management-system`.

## Safety Checks

- Required default-off check matched:
  - `erp-server/src/main/resources/application.yml`: `enabled: ${FLYWAY_ENABLED:false}`
  - `docker-compose.yml`: `FLYWAY_ENABLED: "false"`
- Ordinary H2 test configuration contains `spring.flyway.enabled: false`.
- `SalesOrderItem.java` SHA-256 remains the pre-Task-11 value `9646AD2E6DF49CDFC261322601705CA01827F73EB6CBA57EDB19A588A118E415`.
- `README.md` hash remains identical to `pre-task-11`.
- V1's schema body is byte-for-byte identical to the pre-Task-11 `sql/schema.sql` body after excluding the Compose-only `CREATE DATABASE`/`USE` prologue.
- Proof-log scan found zero matches for the test database password, Bearer authorization, JSON password fields, or JWT-shaped values.
- No `docker compose build`, `docker compose up`, deployment, backup, remote-state operation, persistent MySQL/Redis connection, or persistent DDL/DML was executed.

## Regression Verification

Command:

```powershell
cd erp-server
mvn -Dtest=LookupControllerIntegrationTest test
```

Result: exit code `0`; tests run `9`, failures `0`, errors `0`, skipped `0`. This confirms the ordinary H2 test profile still starts with Flyway disabled.

## Concerns and Unverified Items

- Flyway 11.7.2 emits a runtime warning that MySQL 8.4 is newer than its latest tested MySQL version (8.1). Both required MySQL 8.4 migration scenarios pass, but the warning should be reassessed before the persistent approval gate.
- The full Maven suite was not rerun in this scoped preparation task. The controller's immediately preceding Task 10 evidence records two unrelated stale Dashboard assertions; Task 11 ran its required migration tests plus the 9-test H2 regression.
- Steps 7-10 were not executed. No persistent backup, schema/history inspection, V2 application, entity modification, backend build/deploy, health check, or rollback exercise occurred.
- Task 11 persistent phase, `P2-04`, and source-current Compose verification must not be marked complete from this report.

---

## Preparation Fix Round 1

### Status

`DONE_WITH_CONCERNS`

The independent review's single Important fresh-volume seed finding is addressed. The previously recorded Flyway 11.7.2/MySQL 8.4 warning remains a pre-Step-8 concern and was not changed in this scoped round.

### Changes

- `sql/data.sql`
  - The seven seeded `sales_order_item` rows now use an `INSERT ... SELECT` joined to `sales_order`.
  - Each row receives the exact parent order `created_at` and `updated_at`; no defaults, triggers, or nullable-column weakening were introduced.
- `erp-server/src/test/java/com/example/erp/migration/FlywayMigrationMySqlTest.java`
  - Added a third independent disposable MySQL 8.4 scenario that executes the real root `sql/schema.sql`, `sql/permission.sql`, and `sql/data.sql` in Compose order.
  - The scenario asserts exactly seven seeded order-item rows and zero rows with null or parent-mismatched timestamps.

### RED evidence

Command:

```powershell
cd erp-server
mvn '-Dtest=FlywayMigrationMySqlTest#freshComposeSchemaAndSeedUseParentOrderTimestamps' test
```

Result: exit `1`; 1 test executed and failed with `expected: <0> but was: <7>`. All seven seeded order-item rows existed, but all seven had timestamps different from their parent order under the pre-fix `sql/data.sql`. Transcript: `task-11-preparation-fix-round-1-red.log`.

### GREEN evidence

Commands:

```powershell
cd erp-server
mvn -Dtest=FlywayMigrationMySqlTest test
mvn -Dtest=LookupControllerIntegrationTest test
```

Results:

- Disposable MySQL scenarios: 3/3 passed, including empty V1/V2, historical baseline/V2, and exact Compose schema/permission/data initialization.
- Ordinary H2 regression: 9/9 passed with Flyway disabled.
- Post-test `docker ps`: zero running containers.
- No Compose service, persistent MySQL/Redis volume, migration deployment, image build, backup, or remote-state operation was used.

### Remaining concerns and gate

- Flyway 11.7.2 still warns that MySQL 8.4 is newer than its latest tested MySQL version. All three exact-engine scenarios pass; the warning remains explicitly scheduled for reassessment before persistent Step 8.
- Steps 7-10, `SalesOrderItem.java`, persistent V2, backend build/deploy, `P2-04`, and source-current Compose verification remain incomplete and separately gated.
