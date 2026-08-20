# Task 15 Backend Test Review

## Scope

- Reviewed `erp-server/src/test/java/com/example/erp/ErpApiIntegrationTest.java` against the `pre-task-15` snapshot.
- Reviewed `erp-server/src/test/java/com/example/erp/migration/FlywayMigrationMySqlTest.java` against the `pre-task-15` snapshot.
- Cross-checked the Dashboard production clock/range implementation and the fixed-clock Dashboard integration suite.
- Cross-checked `task-15-dashboard-stale-red.log`, `task-15-dashboard-stale-green.log`, `task-15-maven.log`, and `task-15-maven-green.log`.
- Did not run Docker, MySQL, Flyway, Compose, or any persistent-database operation.

## Findings

### Critical: 0

### Important: 0

### Minor: 2

1. `ErpApiIntegrationTest` now derives expected months from the same application `Clock` used by the Dashboard service. This correctly removes stale calendar literals and still checks the requested range length and both endpoints, so it does not conceal an off-by-one range defect. The separate `DashboardMetricsIntegrationTest` supplies stronger independent coverage with a fixed Shanghai clock, all supported ranges, missing-month filling, values, and an invalid-range case. The remaining weakness is only a theoretical month-boundary race between the test's `YearMonth.now(...)` call and the request's service call, plus some coupling to the application clock. This is non-blocking; if this smoke test is changed later, a fixed test clock would make it fully deterministic.

2. `@EnabledIfSystemProperty(named = "test", matches = ".*FlywayMigrationMySqlTest.*")` couples the opt-in gate to Maven Surefire's built-in `test` selector property and to the class name. Under the active Surefire 3.5.4 configuration this contract is valid: the plugin descriptor defaults `promoteUserPropertiesToSystemProperties` to `true`, so `mvn -Dtest=FlywayMigrationMySqlTest test` exposes the selector as a JVM system property and enables the class, while plain `mvn test` leaves it absent and skips the class. A more intention-revealing small-scope alternative would be a dedicated property such as `runFlywayMigrationTests=true`, but that would require updating the documented command to pass both the selector and the opt-in property. The current implementation is acceptable for this stage.

## Evidence Assessment

- The stale red log records `ErpApiIntegrationTest` at `30` tests with `2` failures: the old hard-coded first month expected `2024-06` but received `2025-12`, and the unsupported `2m` request returned HTTP `400`.
- The targeted green log records the revised `ErpApiIntegrationTest` at `30/30`, zero failures/errors/skips, and `BUILD SUCCESS`.
- The first full Maven log records `116` tests with zero assertion failures, `3` environment errors from `FlywayMigrationMySqlTest`, `3` Atomic MySQL skips, and `BUILD FAILURE` because Docker was unavailable.
- The post-gate full Maven log records `116` tests, zero failures/errors, `6` skips (`3` Atomic MySQL plus `3` Flyway), and `BUILD SUCCESS`.
- The plain-test skip side of the Flyway gate therefore has fresh runtime evidence. The explicit Flyway command was deliberately not executed in this review, so migration behavior itself remains unverified in Task 15 until an approved Docker-capable run produces `3/3` executed tests.

## Conclusion

The two backend test changes are fit for the current Task 15 stage. There are no Critical or Important findings. The Dashboard assertions are materially better than the stale literals and are backed by a deterministic fixed-clock suite. The Flyway condition implements the intended plain-versus-explicit Maven split under the current Surefire version, with only minor coupling and an outstanding environment-dependent execution gap that must not be reported as passed.
