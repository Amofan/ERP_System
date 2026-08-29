# ERP Ant Design Pro UI Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

> **文档状态（2026-08-26）：** 未采用的历史视觉方向。当前项目继续使用 Vue 3 与 Element Plus，不应将本文的 Ant Design Pro 改造要求视为现行承诺；后续审计见 `docs/audits/2026-08-26-plan-code-line-audit.md`。

**Goal:** Make all authenticated ERP pages use the approved Ant Design Pro standard visual system without changing business behavior.

**Architecture:** Retain Vue 3 and Element Plus. Centralize visual tokens in the existing global stylesheet, remove shell-level route-specific sizing, then apply the shared system to reusable table and drawer components plus the two data-dense dashboard pages.

**Tech Stack:** Vue 3, TypeScript, Element Plus, ECharts, Vite, Vitest, Playwright.

## Global Constraints

- Do not add `ant-design-vue` or any other dependency.
- Keep all API adapters, route paths, permissions, status transitions, forms, and existing interactive controls unchanged.
- Use fixed CSS tokens and responsive grid rules; do not introduce route-specific `vw`, `translate`, `nth-child` layout offsets, or ECharts canvas transforms.
- Preserve the existing 900px mobile breakpoint and use ASCII-only source edits unless the existing file already contains Chinese UI text.
- Do not make commits because this workspace is not a Git checkout.

---

### Task 1: Establish Global Ant Design Pro Shell

**Files:**
- Modify: `erp-web/src/assets/styles/index.css`
- Modify: `erp-web/src/layouts/DefaultLayout.vue`
- Modify: `erp-web/src/components/layout/AppSidebar.vue`
- Modify: `erp-web/src/components/layout/AppHeader.vue`

**Interfaces:**
- Consumes: existing `useAppStore`, `useAuthStore`, router metadata, and Element Plus global variables.
- Produces: stable `--erp-*` tokens used by every authenticated page and a route-independent application shell.

- [ ] Replace global color, spacing, sidebar, header, border, and control tokens with the approved values from the design document.
- [ ] Map the tokens to Element Plus variables for primary color, font color, border color, radius, button height, input height, table colors, pagination, drawer, and dialog surfaces.
- [ ] Delete `prototypePage`, route-specific CSS custom properties, and page-specific desktop padding from `DefaultLayout.vue`; retain the sidebar-collapse margin behavior and page transition.
- [ ] Normalize sidebar width to 208px, collapsed width to 64px, menu item height to 48px, and remove wide-screen font/position overrides.
- [ ] Normalize header height to 64px, remove desktop `vw` scaling, and retain all current utility controls and mobile hiding behavior.
- [ ] Run `npm run build` from `erp-web` and fix any TypeScript or template regression.

### Task 2: Standardize Shared Business Workspace Components

**Files:**
- Modify: `erp-web/src/components/common/BusinessTablePage.vue`
- Modify: `erp-web/src/components/common/RecordDrawer.vue`

**Interfaces:**
- Consumes: unchanged `BusinessPageConfig`, `apiAdapter`, auth permissions, existing drawer events, and Element Plus components.
- Produces: one responsive query-toolbar, table, pagination, action, and drawer styling system for sales, purchase, inventory, production, finance, customers, suppliers, and users.

- [ ] Replace module-dependent desktop table height selection with one stable desktop `calc(100vh - ...)` height and preserve the existing mobile height behavior.
- [ ] Replace all desktop `vw`, `translate`, supplier `nth-child`, and module-specific form-offset CSS with a wrapped flex toolbar, 32px controls, and 54px/56px table rows.
- [ ] Keep action visibility, confirmations, validation, loading states, pagination, error retry, and export behavior unchanged.
- [ ] Set drawer, read-only field, order-detail grid, and footer spacing to the global tokens; retain existing desktop and mobile order-item layouts.
- [ ] Run `npm test -- --run` from `erp-web` and correct any affected component tests.

### Task 3: Rebalance Dashboard and Sales Report Panels

**Files:**
- Modify: `erp-web/src/views/dashboard/index.vue`
- Modify: `erp-web/src/views/reports/sales.vue`

**Interfaces:**
- Consumes: unchanged dashboard and report adapter response types, EChart component props, filter lookup functions, and route controls.
- Produces: responsive KPI, chart, data table, and filter layouts without per-resolution visual corrections.

- [ ] Replace `vw` heights and width reductions in dashboard grids with fixed, token-based panel heights plus responsive grid breakpoints.
- [ ] Preserve dashboard data loading, 6/9/12-month trend switching, table data, and RouterLinks.
- [ ] Replace report `vw` dimensions and chart-canvas transform with responsive CSS grid, stable panel heights, standard filter controls, and readable chart/table regions.
- [ ] Preserve report filtering, lookup loading and retry, pagination, exporting, and empty/error states.
- [ ] Run `npm run build` from `erp-web` and inspect the generated CSS for route-specific layout patches.

### Task 4: Validate the Unified Experience

**Files:**
- No production source changes expected.
- Use: existing Playwright configuration and browser screenshot tooling.

**Interfaces:**
- Consumes: the running frontend and existing smoke/visual tests.
- Produces: fresh evidence that desktop and mobile layouts render without overlaps or blank chart canvases.

- [ ] Run `npm test -- --run`, `npx vue-tsc --noEmit -p tsconfig.app.json`, and `npm run build` from `erp-web`.
- [ ] Start the frontend on an available local port, then visit `/dashboard`, `/customers`, and `/reports/sales` in `1600x900` and `390x844` viewports.
- [ ] Capture screenshots and verify sidebar/header dimensions stay stable, toolbar controls remain visible, tables retain accessible action controls, and dashboard/report ECharts draw nonblank pixels.
- [ ] Run `git diff --check` only if Git metadata is available; otherwise report that the workspace is not a Git checkout.
