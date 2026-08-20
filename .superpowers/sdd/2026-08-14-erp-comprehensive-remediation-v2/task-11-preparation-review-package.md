# Task 11 Preparation Review Package

## Review scope

Review only Task 11 preparation Steps 1-6. Do not assess or implement persistent phase Steps 7-10 as completed.

Read these files first:

1. `task-11-brief.md` - exact requirements and safety design.
2. `task-11-preparation-dispatch.md` - controller scope and hard boundaries.
3. `task-11-report.md` - implementer report and declared concerns.
4. `task-11-preparation-review-package.diff` - complete pre/post no-index source diff.
5. Current source for every changed file when line-level verification is needed.

## Evidence

- Implementer RED: `task-11-red-proof.log`
  - 2 tests failed because V1/V2 resources were absent before implementation.
- Implementer GREEN: `task-11-green-proof.log`
  - disposable MySQL migration scenarios 2/2 passed.
- Controller GREEN: `task-11-controller-migration.log`
  - fresh disposable MySQL migration scenarios 2/2 passed.
- Controller H2 regression: `task-11-controller-h2-regression.log`
  - `LookupControllerIntegrationTest` 9/9 passed with ordinary H2 Flyway disabled.
- Post-verification Docker metadata: zero running containers.
- Proof-log secret scan: no test database password, Bearer material, JSON password, or JWT-shaped match.
- `SalesOrderItem.java` SHA-256 remains `9646AD2E6DF49CDFC261322601705CA01827F73EB6CBA57EDB19A588A118E415`, identical to `pre-task-11`.
- `README.md` is unchanged.

## Required review questions

- Does the implementation conform exactly to preparation Steps 1-6 while leaving Steps 7-10 gated?
- Is V1 a correct pre-V2 baseline, free of development account data/credentials, and safe for both empty and baseline-on-migrate scenarios?
- Is V2 the bounded forward SQL required by the brief, with correct backfill and NOT NULL conversion?
- Do the two tests materially prove independent disposable MySQL scenarios, history semantics, backfill equality, final nullability, and `validate()` success?
- Are normal application, Compose, and ordinary H2 starts explicitly migration-off by default?
- Does any code path modify/deploy `SalesOrderItem` or reach the persistent Compose MySQL/Redis volumes?
- The Boot-managed dependency resolves Flyway 11.7.2 and logs that MySQL 8.4 is newer than its tested maximum 8.1. Classify whether this is a load-bearing defect before persistent approval, a preparation-stage concern, or acceptable evidence-backed risk.
- The safety-design prose mentions dynamic test properties, while the implementation uses a direct programmatic Flyway instance per disposable container. Determine whether this violates a required behavior or is an equivalent/stronger isolation mechanism.
- Identify regressions, missing tests, sensitive-data exposure, or scope creep.

## Review contract

Do not edit source and do not rerun tests. Write the independent review to `task-11-preparation-review.md` with:

- verdict: `APPROVED` or `CHANGES_REQUESTED`;
- findings ordered Critical, Important, Minor;
- precise absolute file/line references;
- explicit treatment of the Flyway/MySQL warning and programmatic-vs-dynamic-property point;
- final open counts and whether Task 11 preparation may be checkpointed without implying Task 11/P2-04/source-current Compose completion.
