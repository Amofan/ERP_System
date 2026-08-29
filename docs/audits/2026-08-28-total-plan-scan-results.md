# ERP Total Plan Bounded Scan Results

**Generated:** 2026-08-28
**Input:** `docs/audits/2026-08-28-total-plan-current-file-manifest.txt`
**Scope:** Text files listed in the Task 1 manifest; scanner, allowlist, and result files are self-excluded.
**Disclosure boundary:** Findings contain rule id, relative path, line number, and classification only. Matched text and secret values are never emitted.

## Classification Counts

| Classification | Count |
|---|---:|
| confirmed-issue | 0 |
| intentional-test-fixture | 2 |
| documented-local-example | 6 |
| requires-human-review | 0 |

## Findings

| Rule | Path | Line | Classification |
|---|---|---:|---|
| HISTORICAL_LOOKUP_DASHBOARD_VALUE | docs/audits/2026-08-14-remediation-checkpoints.md | 929 | documented-local-example |
| HISTORICAL_LOOKUP_DASHBOARD_VALUE | docs/superpowers/plans/2026-08-14-erp-comprehensive-remediation-v2.md | 907 | documented-local-example |
| HISTORICAL_LOOKUP_DASHBOARD_VALUE | docs/superpowers/plans/2026-08-14-erp-comprehensive-remediation-v2.md | 1807 | documented-local-example |
| HISTORICAL_LOOKUP_DASHBOARD_VALUE | erp-server/src/test/resources/data-test.sql | 16 | intentional-test-fixture |
| HISTORICAL_LOOKUP_DASHBOARD_VALUE | erp-web/tests/dashboard.test.ts | 71 | intentional-test-fixture |
| HISTORICAL_LOOKUP_DASHBOARD_VALUE | sql/data.sql | 6 | documented-local-example |
| SECRET_PRIVATE_KEY | docs/superpowers/plans/2026-08-14-erp-plan-gap-closure.md | 572 | documented-local-example |
| UNFINISHED_MARKER | docs/superpowers/plans/2026-08-27-full-plan-audit-gap-closure.md | 242 | documented-local-example |

## Result

Scanner completed with 8 candidate(s); unresolved candidates are explicitly classified as `requires-human-review`.
