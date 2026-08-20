# ERP Ant Design Pro UI Design

## Goal

Unify the ten authenticated ERP pages into a restrained Ant Design Pro-style workspace while preserving routes, permissions, API calls, forms, and workflow behavior.

## Chosen Direction

Use the approved Ant Design Pro standard direction: a `#001529` work sidebar, `#1677ff` primary actions, neutral content canvas, 8px surface corners, and compact enterprise data density. Keep Element Plus as the component library; this is a visual-system and layout refactor, not a component-library migration.

## Visual System

- Page canvas: `#f5f5f5`; surface: `#ffffff`; primary text: `#1f1f1f`; secondary text: `#595959`; muted text: `#8c8c8c`; border: `#f0f0f0`.
- Primary: `#1677ff`, hover `#4096ff`, active `#0958d9`; success `#52c41a`; warning `#faad14`; danger `#ff4d4f`.
- Desktop shell: 208px sidebar, 64px header, 24px content padding. Collapsed sidebar is 64px. The mobile breakpoint remains 900px.
- Controls use 32px default height; primary list-toolbar actions may use 40px only where the existing layout needs a clear command group.
- Tables use a 54px header row and 56px data rows at desktop widths, with stable column alignment and a compact action column.
- Cards use a 6px to 8px radius, a `#f0f0f0` border, and a subtle one-level shadow only where a card is a real working surface.

## Layout Rules

- Remove route-specific `vw`, `translate`, `nth-child`, and canvas scaling patches. A page must not change sidebar width, header height, content origin, font size, or control size when navigating between business modules.
- The sidebar stays fixed and scrollable independently. Its menu items have one neutral, hover, active, and keyboard-focus treatment. The collapse action is visually separate from the route menu.
- The header has one consistent breadcrumb area and utility action area. Existing page search, fullscreen, notifications, profile, password change, and logout behavior remain unchanged.
- List pages share one query-toolbar rhythm: wrapped inline filters, then a clear command group for query, reset, create, and export. Table content scrolls inside the available page height without module-specific `vw` heights.
- Dashboard and sales report panels use stable grid tracks and fixed responsive panel heights. ECharts receives available container dimensions without CSS scale transforms.

## Scope

Modify global CSS, shell layout, sidebar, header, shared business table, shared drawer, dashboard, and sales report CSS. Preserve all component props, events, API adapter calls, router metadata, permissions, form validation, test IDs, and business status actions.

## Validation

Run TypeScript/build checks and relevant frontend tests. Start the local frontend and capture desktop (`1600x900`) and mobile (`390x844`) screenshots for a representative list page, dashboard, and sales report. Check that no text overlaps, search controls wrap cleanly, tables retain reachable actions, and charts render without blank canvases.
