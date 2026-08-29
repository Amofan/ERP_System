# ERP Literal Total-Plan Verification

**Verified:** 2026-08-28
**Purpose:** Record the current execution evidence used by the literal
total-plan closure follow-up. Historical reports retain their original dates
and are not rewritten by this record.

## Executed Evidence

| Command | Result | Scope and boundary |
|---|---|---|
| `cd erp-server; mvn test` | Exit 0; 146 tests, 0 failures, 0 errors, 8 skipped | Ordinary backend suite. The skipped specialist tests are approval/configuration gated; this is not a persistent-MySQL write result. |
| `cd erp-server; mvn "-Dtest=FlywayMigrationMySqlTest" test` | Exit 0; 5 tests, 0 failures, 0 errors, 0 skipped | Disposable Testcontainers MySQL only. It does not connect to the persistent Compose MySQL volume. |
| `cd erp-web; npm test` | Exit 0; 133 tests passed | Frontend unit evidence. |
| `cd erp-web; npx vue-tsc --noEmit -p tsconfig.app.json` | Exit 0; 0 diagnostics | Type-check evidence. |
| `cd erp-web; npm run build` | Exit 0; 2341 modules transformed | Production build evidence. Existing third-party PURE-annotation and large-chunk warnings remain. |
| `cd erp-web; npm run test:e2e` | Exit 0; 40 passed | Mock adapter browser suite, including its fixed-threshold visual coverage. |
| `cd erp-web; npm run test:e2e:real` | Exit 0; 14 passed | Isolated H2 real-adapter browser suite; it does not prove persistent Compose business writes. |
| `cd erp-web; npm run test:e2e:compose` | Exit 0; 13 passed | Authorized persistent Compose structure suite: one delayed-login regression plus 12 routes at three viewports. It is structural dynamic-data evidence, not a real-data pixel baseline. |

## Persistent-Write Gate

`AtomicUpdateMySqlRegressionTest` was not executed in this 2026-08-28
verification window. Although it rolls back its test transactions, it writes to
the persistent MySQL target before rollback and therefore requires separate,
current-turn approval under `AGENTS.md`. The historical approved result is not
reported here as a fresh execution result.

The authorized Compose browser suite is also not zero-write: authentication
updates the test administrator's login timestamps and appends `auth.login`.
It does not perform business creation, update, deletion, migration, DDL,
backup/restore, volume operations, image builds, or deployment.

## Current Classification Source

Use `docs/audits/2026-08-27-erp-total-plan-fact-matrix.md` together with the
final current manifest for the current evidence inventory, and
`docs/audits/2026-08-28-total-plan-literal-audit.md` for the dated literal
classification. This verification record supplies command-level evidence only;
it does not alter historical plan checkboxes or historical snapshot results.
