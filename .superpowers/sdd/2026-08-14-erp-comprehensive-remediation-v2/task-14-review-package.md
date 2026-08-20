# Task 14 Review Package

Review Task 14 Steps 1-9 only. Do not edit source files and do not run Compose, Docker, database, migration, deployment, or remote commands.

## Required Inputs

- Requirements: `task-14-brief.md`
- Implementer report: `task-14-report.md`
- Full text diff: `task-14-review-package.diff`
- Controller verification: `task-14-controller-verification.md`
- Base snapshot: `pre-task-14/`
- Current snapshot: `post-task-14/`
- Source crop contact sheet: `task-14-source-contact-sheet.png`
- Desktop reference contact sheet: `task-14-desktop-reference-contact-sheet.png`
- Final actual contact sheets:
  - `task-14-controller-actual-1600x900-contact-sheet.png`
  - `task-14-controller-actual-1920x1080-contact-sheet.png`
  - `task-14-controller-actual-390x844-contact-sheet.png`
- Mobile reference contact sheet: `task-14-controller-reference-390x844-contact-sheet.png`
- Final implementer Playwright proof: `task-14-green-proof.log`
- Independent controller Playwright proof: `task-14-controller-playwright.log`
- Image audits: `task-14-image-audit.log`, `task-14-controller-image-audit.log`

## Binding Constraints

- Visual viewports are exactly `1600x900`, `1920x1080`, and `390x844`.
- Screenshot settings are exactly `threshold: 0.20`, `maxDiffPixelRatio: 0.08`, and `fullPage: false`; thresholds must not be weakened.
- Desktop references are deterministic prototype crops normalized by proportional cover, top-left anchored.
- Mobile references are manually reviewed responsive goldens because no independent mobile prototype exists; they must not be described as mobile-prototype 1:1 pixel proof.
- Visual tests use one worker and fixed `zh-CN`, `Asia/Shanghai`, light color scheme, and reduced motion settings.
- Required landmarks, document overflow, local clipping, text/control overlap, nonblank canvases, page errors, and console errors must be enforced.
- Masks default to empty and may not conceal navigation, titles, filters, table columns, KPI cards, chart geometry, or primary actions.
- Existing Task 12 accessibility and Task 13 real-adapter behavior must remain intact.
- Mock, real-adapter, and Compose Playwright stacks may not run concurrently.
- Task 14 Step 10 is excluded and unverified. No Compose or persistent operation is authorized.

## Review Output

Write the review to `task-14-review.md` with:

1. Spec compliance verdict.
2. Code quality verdict.
3. Findings ordered by Critical, Important, then Minor, with exact file and line references.
4. Explicit handling of screenshot/reference integrity, mobile behavior, accessibility preservation, deterministic test behavior, and safety boundaries.
5. A final count of Critical, Important, and Minor findings and whether Task 14 may be checkpointed.

