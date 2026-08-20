# Task 14 Brief - Ten-Page Visual Acceptance

## Source of Truth

- Plan: `docs/superpowers/plans/2026-08-14-erp-comprehensive-remediation-v2.md`, Task 14 Steps 1-9.
- Prototype overview: `b5435616-2a4b-4d72-bb79-d9b259e699c7.png`.
- Prototype SHA-256: `76BB236C52EFDEB4EEA10EFAEEB5FA034E0770B5EC7562EF70108702B5B17C4A`.
- Prototype dimensions: 1536x1024.
- Pre-task snapshot: `pre-task-14/` with 22 present files, 42 planned missing artifacts, and the source-image hash.

The prototype is authoritative for the desktop ERP layout. Preserve the quiet, dense, work-focused visual language already present: dark navigation, white operational canvas, blue primary actions, compact filters/tables, clear status colors, and restrained radii. Do not introduce a new brand direction, marketing layout, decorative illustration, gradients, oversized headings, or unrelated interactions.

## Fixed Acceptance Contract

- Viewports: `1600x900`, `1920x1080`, `390x844`.
- Playwright screenshot parameters: `threshold: 0.20`, `maxDiffPixelRatio: 0.08`.
- Never relax either threshold in response to failures.
- Capture the viewport only (`fullPage: false`).
- Add `data-testid="app-shell"` to the existing `.app-shell` root and require it before capture.
- Use one worker, Chinese locale, Shanghai timezone, light color scheme, reduced motion, loaded fonts, no Element Plus loading mask, disabled CSS animation, and stable ECharts canvases.
- Every viewport must prove no document horizontal overflow, no required landmark clipping, no incoherent text overlap, nonblank canvases where present, and no page/console errors.
- Mock seed dates and sort order must be deterministic.
- Desktop references must be produced only from deterministic prototype crops using cover scaling anchored at top-left. Do not redraw, filter, stretch, or replace the prototype.
- Mobile has no source prototype. Review each 390 screenshot against the prototype's module order, copy, colors, spacing, and interaction hierarchy, then freeze the accepted screenshot as `approved-responsive-golden`. Do not describe it as a mobile prototype pixel proof.

## Page Matrix

Use these exact routes, names, and source rectangles:

| Route | Name | x | y | width | height |
|---|---|---:|---:|---:|---:|
| `/dashboard` | `dashboard` | 7 | 4 | 580 | 405 |
| `/sales/orders` | `sales-orders` | 594 | 4 | 539 | 365 |
| `/purchase/orders` | `purchase-orders` | 1138 | 4 | 391 | 365 |
| `/inventory/list` | `inventory-list` | 8 | 420 | 503 | 266 |
| `/production/orders` | `production-orders` | 520 | 420 | 529 | 266 |
| `/finance/receivables` | `finance-receivables` | 1060 | 420 | 469 | 266 |
| `/reports/sales` | `reports-sales` | 8 | 723 | 391 | 258 |
| `/customers` | `customers` | 409 | 723 | 364 | 258 |
| `/suppliers` | `suppliers` | 779 | 723 | 349 | 258 |
| `/system/users` | `system-users` | 1137 | 723 | 392 | 258 |

Source crops must exclude the numbered captions below each prototype page. If visual inspection proves a rectangle is off by 1-2 pixels, record the exact before/after rectangle in the report; do not change thresholds.

## Required Artifacts

- `docs/audits/visual-baseline-manifest.json` with the exact source, dimensions, thresholds, viewports, ten pages, rectangles, `captureMode: "viewport"`, `rootSelector`, three references, reference kinds, required landmarks, and empty/default dynamic masks.
- `erp-web/scripts/extract-prototype-baselines.ps1` using `System.Drawing.Bitmap.Clone` and top-left anchored cover scaling.
- Ten source crops under `erp-web/e2e/baselines/source/`.
- Twenty desktop prototype-normalized references under `reference/1600x900/` and `reference/1920x1080/`.
- Ten reviewed mobile goldens under `reference/390x844/`.
- Actual screenshots under `erp-web/test-results/visual/actual/<viewport>/` and failure diffs under `erp-web/test-results/visual/diff/<viewport>/`.
- Updated Mock visual suite, Compose structural suite, and all three Playwright configs.
- Evidence report and proof logs under this SDD directory. Contact sheets are encouraged for inspectable source, desktop-reference, and final-actual evidence.

## Required Landmarks

Every page must include `.app-sidebar`, `.app-header`, `[data-testid='app-shell']`, a stable page root/title, filters, primary action controls where applicable, and the page's table/KPI/chart region. The manifest must list concrete locators that exist in the current DOM. Navigation, titles, filters, table columns, KPI values, chart geometry, and primary operations cannot be masked.

## Execution Order

1. Add root/config/manifest/crop script and deterministic stability helpers.
2. Run the crop script; verify PNG format, exact dimensions, nonblank content, source boundaries, and desktop normalization. Create visual contact sheets and inspect them.
3. Extend the visual matrix to 30 viewport cases and capture fixed actual paths.
4. Run the first structural/visual pass. Screenshot differences may fail; infrastructure, missing references, selectors, overflow checks, or blank canvases may not be waved away.
5. Close pages strictly in this order: Dashboard, sales, purchase, inventory, production, receivables, reports, customers, suppliers, users. Complete all three viewports before the next page.
6. Review and freeze 390 goldens only after mobile structure is acceptable.
7. Run final Mock 30-viewport acceptance, then type checking, focused/full frontend tests as appropriate, and production build.
8. Review the final diff and all generated image dimensions/hashes.

## Safety Boundary

- This task covers Steps 1-9 only.
- Do not run Task 14 Step 10 Compose verification.
- Do not start Docker/Compose, MySQL, Redis, migrations, DDL, image rebuilds, deployment, remote writes, or persistent services.
- Do not modify Task 11 entity/migration state.
- If a required production fix falls outside the Task 14 file list, stop and report the exact gap instead of silently widening scope.

## Completion Evidence

Report:

- changed/generated files;
- source crop and reference dimensions plus manual inspection result;
- first meaningful RED command and failure class;
- final 30/30 Mock result with fixed thresholds;
- type/test/build results;
- actual/diff directory state;
- responsive decisions and any recorded 1-2px rectangle corrections;
- warnings and remaining visual limitations;
- confirmation that Step 10 and every persistent/high-risk operation were not executed.

