# Report and Visual Authority Decision

**Date:** 2026-08-14  
**Status:** Accepted for the ERP gap-closure plan

## Authority

- The prototype image is authoritative for visible layout, module presence, KPI labels, and chart composition.
- Written requirements remain authoritative for behavior, APIs, validation, security, persistence, and fields not contradicted by the prototype.
- This rule follows the project requirement to restore the prototype 1:1 and the baseline's stated priority of visual fidelity before extensibility.

## Sales Report

- Visible KPI order: `salesAmount`, `costAmount`, `grossProfit`, `grossMargin`.
- Visible labels: `销售总额`, `销售成本`, `毛利额`, `毛利率`.
- Monthly trend: `salesAmount` bars plus `costAmount` line.
- `orderCount` and `averageOrderValue` remain backend response fields and testable data.
- Do not add two extra KPI cards for those extension fields because they are absent from the prototype.

## Visual Threshold

- Target viewports: `1600x900`, `1920x1080`, `390x844`.
- Playwright image comparison: `threshold: 0.20` and `maxDiffPixelRatio: 0.08`.
- Crop each page from the 1,536 x 1,024 source overview and record the source rectangle in `docs/audits/visual-baseline-manifest.json`.
- Resize each reference crop to the target viewport before comparison; preserve aspect ratio by using the manifest's explicit content rectangle rather than stretching arbitrary whitespace.
- Dynamic masks are prohibited unless the manifest identifies a genuinely nondeterministic region and explains why it cannot be made deterministic.
- Layout, navigation, headings, filters, KPI blocks, table columns, chart geometry, and primary actions must never be masked.

## Scope Boundaries

- This decision does not approve multi-role user assignment or role/permission administration pages.
- This decision does not approve automatic sales/receivable, purchase/inventory, or production/inventory linkage.
- Those behaviors require separate product rules because the baseline presents them as inferred or does not define their workflow semantics.
