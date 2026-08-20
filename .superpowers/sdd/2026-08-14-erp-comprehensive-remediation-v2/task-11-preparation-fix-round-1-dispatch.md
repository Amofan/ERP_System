# Task 11 Preparation Fix Round 1 Dispatch

Address the single Important finding in `task-11-preparation-review.md`.

## Required fix

1. Add a failing regression to `FlywayMigrationMySqlTest` for a third independent disposable MySQL 8.4 container that executes the real root `sql/schema.sql` followed by `sql/data.sql`.
2. The regression must prove the current seed path is invalid before the production seed fix, then after the fix assert:
   - the expected seven seeded `sales_order_item` rows exist;
   - every seeded row has non-null `created_at` and `updated_at`;
   - every seeded row's timestamps equal its parent `sales_order.created_at/updated_at`.
3. Update `sql/data.sql` so seeded order items obtain meaningful timestamps from their parent order. Do not add database defaults or triggers and do not weaken the new `NOT NULL` columns.
4. Rerun all three disposable-MySQL scenarios and the 9-test H2 regression.
5. Append the fix details and exact RED/GREEN results to `task-11-report.md`; write fix transcripts to `task-11-preparation-fix-round-1-red.log` and `task-11-preparation-fix-round-1-green.log`.

## Hard boundaries

- Use only disposable Testcontainers databases. Do not start Compose services and do not connect to or write the persistent MySQL/Redis volumes.
- Do not modify `SalesOrderItem.java`, README, V1, V2, or unrelated source unless the test needs a narrowly justified helper/config change.
- Do not change the Flyway version in this round; its MySQL 8.4 warning is a separately recorded pre-Step-8 concern, not the open review finding.
- Root is not a Git repository; do not commit. Use `pre-task-11-preparation-fix-round-1` as the comparison base.

## Report contract

Return `DONE`, `DONE_WITH_CONCERNS`, `NEEDS_CONTEXT`, or `BLOCKED`; identify the exact files changed, commands/results, container cleanup, and persistent-database safety evidence.
