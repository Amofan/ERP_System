# Task 11 Preparation Dispatch

Implement only Task 11 preparation Steps 1-6 from `task-11-brief.md`.

## Scope

- Add the Flyway and MySQL Testcontainers dependencies and safe disabled-by-default configuration.
- Add the two disposable-MySQL migration scenarios, capture a failing RED proof before migrations/config exist, then implement V1/V2 and capture GREEN proof.
- Update `sql/schema.sql` to the post-V2 shape only after disposable MySQL verification.
- Set explicit `FLYWAY_ENABLED=false` defaults in application configuration and Compose; document the environment switch in `.env.example` if required by the brief.
- Write the implementation report to `task-11-report.md`.

## Hard boundaries

- Do not modify `SalesOrderItem.java` or deploy code that reads the new columns.
- Do not run migration/DDL/DML against the persistent Compose MySQL or Redis volumes.
- Do not run `docker compose build`, `docker compose up --build`, deployment, backup, or any remote-state operation.
- The only allowed database writes are inside disposable Testcontainers MySQL instances created by `FlywayMigrationMySqlTest` and destroyed after the test.
- Do not edit Task 10 or unrelated Dashboard behavior.
- The repository root has no Git metadata; do not commit. Use the existing `pre-task-11` snapshot as the comparison base.

## Report contract

Return `DONE`, `DONE_WITH_CONCERNS`, `NEEDS_CONTEXT`, or `BLOCKED`. Record changed files, RED/GREEN commands and exact results, disposable-container evidence, safety checks, unverified items, and confirmation that no persistent database/Compose/deployment action occurred.
