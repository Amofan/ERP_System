# ERP Total Plan Scan Allowlist

**Review date:** 2026-08-28
**Purpose:** Classify intentional scan candidates by exact rule, path, and line. Candidates without every required field remain `requires-human-review` in the scan result.

| Rule | Path | Line | Classification | Rationale | Review date |
|---|---|---:|---|---|---|
| HISTORICAL_LOOKUP_DASHBOARD_VALUE | docs/audits/2026-08-14-remediation-checkpoints.md | 929 | documented-local-example | Historical RED evidence records a removed dashboard constant. | 2026-08-28 |
| HISTORICAL_LOOKUP_DASHBOARD_VALUE | docs/superpowers/plans/2026-08-14-erp-comprehensive-remediation-v2.md | 907 | documented-local-example | Historical plan forbids the listed dashboard constant. | 2026-08-28 |
| HISTORICAL_LOOKUP_DASHBOARD_VALUE | docs/superpowers/plans/2026-08-14-erp-comprehensive-remediation-v2.md | 1807 | documented-local-example | Historical bounded-scan pattern is documentation, not runtime code. | 2026-08-28 |
| HISTORICAL_LOOKUP_DASHBOARD_VALUE | erp-server/src/test/resources/data-test.sql | 16 | intentional-test-fixture | Isolated backend test customer fixture. | 2026-08-28 |
| HISTORICAL_LOOKUP_DASHBOARD_VALUE | erp-web/tests/dashboard.test.ts | 71 | intentional-test-fixture | Regression assertion verifies the constant is absent. | 2026-08-28 |
| HISTORICAL_LOOKUP_DASHBOARD_VALUE | sql/data.sql | 6 | documented-local-example | Documented local development seed data. | 2026-08-28 |
| SECRET_PRIVATE_KEY | docs/superpowers/plans/2026-08-14-erp-plan-gap-closure.md | 572 | documented-local-example | Historical scanner pattern only; no private-key material is present. | 2026-08-28 |
| UNFINISHED_MARKER | docs/superpowers/plans/2026-08-27-full-plan-audit-gap-closure.md | 242 | documented-local-example | Historical scanner pattern is documentation, not an implementation marker. | 2026-08-28 |
