# ERP Persistent Environment Closure

Date: 2026-08-15 (Asia/Shanghai)

## Current Status

`FULL_ENVIRONMENT_VERIFIED` describes the 2026-08-15 execution window only:
Gates A-E were approved and completed. Disposable Flyway, persistent MySQL
rollback/migration, source-current Compose health and browser smoke all
passed. Gate F was not approved or executed. It is not a present-tense
2026-08-28 closure claim; see
`docs/audits/2026-08-28-current-status-pointer.md` for the canonical current
status.

## Completed Evidence

- Compose configuration parsed successfully without starting services.
- `FlywayMigrationMySqlTest`: 3/3, exit 0, disposable MySQL 8.4 containers only.
- `AtomicUpdateMySqlRegressionTest`: 3/3, exit 0; inspected business values were unchanged after rollback and test variables were cleared.
- Persistent target identity: local `127.0.0.1:3306/erp`, existing `mysql_data_utf8` volume.
- Initial state: `LEGACY_V1`, 7 sales-order items, timestamp columns absent, Flyway history absent.
- Repository-external backup created: 32366 bytes, SHA-256 `839AB4E3064AEC1D72C9CF2C98C8FCACD880231F5FF69C2D7290D270FEC55B98`.
- Persistent migration result: successful baseline version 1 and successful V2; both timestamp columns are `DATETIME NOT NULL`; null count is 0.
- Default backend restored with `FLYWAY_ENABLED=false` and actuator HTTP 200.
- Source-current Compose build succeeded for all four services; backend HTTP 200 and Redis PONG were verified.
- Final `npm run test:e2e:compose`: 1/1 passed across ten routes and three viewports.
- Final `mvn test`: 118 tests, 0 failures, 0 errors and 6 expected gate skips; the six gated tests passed in their dedicated commands.

## Migration Retry Evidence

The first migration attempt stopped because the pre-existing backend image was stale and contained no Flyway libraries or migration resources. No history table or timestamp column was created. After restoring the default backend, only the backend image was rebuilt from the current source. The rebuilt JAR was inspected for Flyway and V2 content before the second attempt, which succeeded.

## Compose Failure And Repair Evidence

The first source-current Compose smoke exposed a production-only Redis cache deserialization failure: cached Dashboard values returned as `LinkedHashMap` instead of named VO types. A regression test reproduced the summary failure before the configuration change. A second test then reproduced immutable trend-list deserialization. Dashboard caches now use explicit typed serializers for summary, trend and product-ratio values. The targeted tests passed 2/2, the backend was rebuilt, and the same Compose smoke passed 1/1 without relaxed assertions.

## Gate Summary

| Gate | Approval | Execution | Result |
|---|---|---|---|
| A | Approved | Executed | Disposable MySQL/Flyway 3/3 passed |
| B | Approved | Executed | Persistent identity/schema/history checks completed |
| C | Approved | Executed | Persistent atomic regression 3/3 passed and rolled back |
| D | Approved | Executed | Backup created; V1 baseline and V2 migration verified |
| E | Approved | Executed | Current images, health, Redis and Compose E2E passed |
| F | Not approved | Not executed | No deployment or remote state change |

## Retained Risks

- Flyway 11.7.2 warns that MySQL 8.4 is newer than its latest tested MySQL 8.1.
- The backup has a size and SHA-256 integrity check but has not been restored into an isolated MySQL instance.
- MySQL DDL is not application-transactional; the successful post-migration schema/history checks are the current acceptance evidence.
- The workspace root is not a Git checkout, so source identity uses file manifests and image IDs rather than commits.
- Deployment and remote state remain untouched.
- Chapter 31 automatic business linkage remains a product-decision item.

## Final Environment State

MySQL, Redis, backend and frontend were stopped because all four were stopped before this plan began. Named volumes were preserved. No `down -v`, volume deletion, remote deployment, automatic backup restore or reverse DDL was executed.

## Safety Closure

The final manifest parses as JSON, the plan has no unchecked steps, the bounded placeholder scan returned no matches, inspected source/evidence files have no trailing whitespace, the temporary Flyway override is absent, and all `MYSQL_TEST_*` variables are unset. Standard `git diff --check` is unavailable because the workspace root is not a Git checkout; file hashes, timestamps and direct whitespace checks are recorded instead.

## Current Status Addendum / 2026-08-27

The tables and conclusions above describe their 2026-08-15 historical execution window; they do not represent the current persistent Compose state on 2026-08-27. Current status is based on `docs/audits/2026-08-27-erp-total-plan-code-line-audit.md` and actual read-only checks performed on 2026-08-27: the persistent Compose `flyway_schema_history` contains successful V1, V2, V3 and V4 rows, while normal application and Compose backend startup retain `FLYWAY_ENABLED=false`.

`npm run test:e2e:compose` is not a zero-write check. It logs in to the persistent system, updates the administrator `last_login_at` and `updated_at` timestamps, and writes an `auth.login` audit record.

`AtomicUpdateMySqlRegressionTest` was separately approved and run again in the 2026-08-27 execution window: 3/3 passed with transactional rollback assertions, and all `MYSQL_TEST_*` variables were cleared without recording their values. The atomic result in this report's Gate C table remains historical 2026-08-15 evidence; the current result is recorded in the 2026-08-27 audit.

## Task 4 Read-only Reverification / 2026-08-27

The historical backup file was rechecked without opening its contents: it exists, its size is still 32,366 bytes, and its SHA-256 matches the 2026-08-15 manifest. This verifies metadata integrity only; isolated restoration remains unverified.

The current persistent schema was queried read-only. `flyway_schema_history` has successful V1 baseline, V2 timestamps, V3 product catalog/BOM, and V4 BOM-permission entries. `sales_order_item.created_at` and `updated_at` are non-null `DATETIME` columns. The same check recorded business row counts and current Compose health, and verified that the normal backend runtime still has `FLYWAY_ENABLED=false`.

The source V2 migration, `SalesOrderItem` base-entity timestamp inheritance, and current backend image/startup metadata establish source/schema correspondence. They do not turn the historical report into a reproducible forward-deployment or rollback demonstration. `docs/audits/2026-08-27-persistent-flyway-recheck.ps1` preserves the allowed read-only recheck commands; it has no migration, DDL, DML, restoration, rollback, or image-build action.

## Approved Release / Rollback Rehearsal Addendum / 2026-08-28

The historical 2026-08-15 Gate table above is retained unchanged. On 2026-08-28, after separate user authorization, the current workspace ran `docs/audits/2026-08-28-flyway-release-rollback-rehearsal.ps1`. The isolated evidence in `docs/audits/2026-08-28-flyway-release-rollback-rehearsal.json` records: manifest-matched pre-V2 backup import; current backend image startup with Flyway enabled through V1 baseline, V2, V3 and V4; seven preserved `sales_order_item` rows; two non-null timestamp columns and zero nulls; bounded V2 rollback preserving rows while removing only V2 columns/history; and a fresh backup import reproducing the pre-V2 schema. Temporary containers were removed.

The same run stopped only the persistent `backend` service, started a Flyway-enabled current image against the existing V4 database, and restored the normal backend. History remained V1-V4 and stable business counts remained `5/7/5/0/0`; no persistent volume was deleted or rebuilt and no business DML was run. Final Compose status reported backend/MySQL healthy, Actuator `UP`, and normal runtime `FLYWAY_ENABLED=false`. This addendum proves the current release-safety rehearsal, but it does not reconstruct the original historical console timestamps or exact entity-image deployment order.
