# ERP Persistent Environment Closure

Date: 2026-08-15 (Asia/Shanghai)

## Current Status

`FULL_ENVIRONMENT_VERIFIED`: Gates A-E were approved and completed. Disposable Flyway, persistent MySQL rollback/migration, source-current Compose health and browser smoke all passed. Gate F was not approved or executed.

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
