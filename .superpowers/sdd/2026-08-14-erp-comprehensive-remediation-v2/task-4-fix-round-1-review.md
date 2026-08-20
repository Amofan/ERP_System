# Task 4 Fix Round 1 Scoped Re-review

## Verdict

- Finding 1: `ADDRESSED` - sales-report category projection, grouping, and filtering now consistently use `TRIM(i.category)`; the regression test covers Lookup, summary, details, and category aggregation.
- Finding 2: `ADDRESSED` - create defaults a missing status to `ACTIVE`, while update preserves the existing status unless the request explicitly supplies one.
- Finding 3: `ADDRESSED` - the active `REPORT_VIEWER` role is recreated and asserted inside isolated transactional test state.
- Finding 4: `ADDRESSED` - update coverage includes department/role changes, omitted status, inactive role, invalid department, and rollback/no partial mutation.

No new Critical or Important regression was found in the scoped re-review.

## Evidence Pointers

- `erp-server/src/main/java/com/example/erp/reports/service/impl/SalesReportServiceImpl.java`
- `erp-server/src/main/java/com/example/erp/system/service/impl/SysUserServiceImpl.java`
- `erp-server/src/test/java/com/example/erp/lookup/LookupControllerIntegrationTest.java`
- `task-4-fix-round-1-review-package.md`
- `task-4-fix-round-1-red.log`
- `task-4-fix-round-1-green.log`

The reviewer did not rerun tests. The controller separately reran the targeted suite, the full Maven suite, and frontend type checking before accepting this verdict.
