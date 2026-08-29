# Compose Login Stability Verification

**Verified:** 2026-08-28
**Scope:** Playwright acceptance synchronization for the persistent local Compose stack.

## Root Cause

The prior login helper clicked Login and immediately used Playwright's
default five-second URL assertion. The shared Axios client permits a
15-second request timeout. A slow but valid login could therefore remain in
the page loading state at five seconds and be reported as a navigation
failure before the POST /api/auth/login response existed.

## Red-Green Evidence

| Check | Result |
|---|---|
| Dashboard repeat before change | --repeat-each=5: 5 passed |
| Controlled delayed-login regression before change | Delayed the real login response by 6 seconds; the URL assertion failed at 5 seconds while the page remained at /login |
| Controlled delayed-login regression after change | 1 passed |
| Full Compose structure suite after change | 13 passed: one delayed-login regression plus 12 routes x 3 viewports |

The helper now registers a waitForResponse predicate before the click,
asserts HTTP 200 for POST /api/auth/login, and uses the same 15-second bound
for dashboard navigation. It continues to require the visible administrator
identity after routing.

## Boundary

npm run test:e2e:compose is an authorized local acceptance operation. Each
login updates the test administrator's last_login_at and updated_at and
appends auth.login; it does not create, update, or delete business records,
run migrations, or change Compose service state. The test is structural
dynamic-data evidence, not fixed-threshold real-data pixel evidence.
