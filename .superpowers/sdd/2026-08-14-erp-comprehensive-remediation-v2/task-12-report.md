# Task 12 Implementation Report

**Status:** DONE  
**Date:** 2026-08-15  
**Scope:** Header 行为、可访问名、请求级 busy/disabled 状态、应收统计状态和报表明细空状态。

## Implemented

- 为 Header 的侧栏切换、页面搜索、全屏、应用、通知和用户菜单按钮补齐稳定中文 accessible name；侧栏底部折叠按钮根据状态提供“收起侧栏/展开侧栏”。
- 将页面导航定义集中为 `navigationPages`，路由和侧栏菜单复用同一配置；Header 从当前 router meta 构建权限过滤后的页面搜索索引。
- 全局搜索展示页面标题、模块和 route；选择后执行真实路由跳转，无匹配时展示“暂无匹配页面”，未伪造业务记录搜索。
- 通知中心移除静态未读数和假通知，明确展示“暂无通知”。
- 用户菜单提供真实的个人信息摘要、修改密码和退出登录；个人信息仅展示已有用户数据，不新增资料编辑契约。
- 修改密码通过 `apiAdapter.changePassword` 复用 `/auth/change-password`；Mock 保留原有本地校验行为。
- `BusinessTablePage` 使用 `action:recordId` busy map 管理删除、审核/状态动作和收款等请求；保存与导出也有请求级防重，所有状态均在 `finally` 恢复。
- 行操作改为可 disabled/loading 的 link button；下拉状态动作在请求中禁用对应入口和“更多”触发器。
- `RecordDrawer` 保存期间禁用保存和取消，且阻止重复 submit。
- 应收统计增加固定高度 Skeleton、可重试 Error alert 和成功摘要切换；销售报表零明细使用明确的共享 EmptyState。
- 扩展浏览器验收，覆盖真实键盘 Enter/Space、焦点、路由搜索、空通知、账户菜单和移动端行操作。

## Changed Files

- `erp-web/src/components/layout/AppHeader.vue`
- `erp-web/src/components/layout/AppSidebar.vue`
- `erp-web/src/router/index.ts`
- `erp-web/src/stores/auth.ts`
- `erp-web/src/api/adapter.ts`
- `erp-web/src/components/common/BusinessTablePage.vue`
- `erp-web/src/components/common/RecordDrawer.vue`
- `erp-web/src/views/finance/receivables.vue`
- `erp-web/src/views/reports/sales.vue`
- `erp-web/tests/accessibility-and-busy.test.ts`
- `erp-web/e2e/visual-matrix.spec.ts`

The production build regenerated `erp-web/dist` as a verification artifact.

## TDD Evidence

### RED

Command:

```powershell
cd erp-web
npm test -- --run tests/accessibility-and-busy.test.ts
```

Result: **1 test file failed; 4 failed, 3 passed**. Expected failures covered missing Header accessible names/real content, duplicate save submission, and missing receivable statistics Skeleton. Proof: `task-12-red-proof.log`.

### GREEN and Regression

Final fresh verification:

- Targeted Vitest: **7/7 passed**.
- Targeted Playwright: **3/3 passed** with the standard Vite server on port 5175 and frontend Mock adapter mode; no Compose/backend service was started.
- Full Vitest: **86/86 passed across 12 files**.
- `npx vue-tsc --noEmit -p tsconfig.app.json`: **exit 0**.
- `npm run build`: **exit 0**, 2317 modules transformed.
- Snapshot diff check: **clean**.
- RED/GREEN proof sensitive-value scan: **no Bearer token, stored token, mock JWT, or JSON password payload match**.

Proof: `task-12-green-proof.log`.

## Coverage Notes

- Duplicate-submit tests cover create/save, delete, approve/status action, export, and receivable payment while promises remain pending.
- Browser acceptance covers stable control names, focus, Enter/Space activation, matching and empty route search, empty notifications, profile summary, password dialog, logout menu presence, and mobile row actions.
- Existing dashboard chart acceptance was aligned with the current validated default `6m` contract instead of the stale `近9个月` assertion.

## Unverified / Remaining Concerns

- The full 10-page visual matrix was not rerun; only the requested `names|keyboard|actions` slice ran.
- Real backend password submission was not exercised in a browser; the adapter path is compile-checked and continues to target `/api/auth/change-password` through the existing request base URL.
- Build retains existing third-party PURE-annotation warnings and >500 kB chunk-size warnings; neither was introduced as Task 12 behavior.
- Root is not a Git repository, so review used `pre-task-12` snapshots plus `git diff --no-index`; no commit was created.

## Safety Confirmation

- No Compose command was run.
- No persistent MySQL or Redis connection/write was performed.
- No migration, DDL, Docker rebuild, deployment, remote-state change, or Task 11 persistent work was performed.
