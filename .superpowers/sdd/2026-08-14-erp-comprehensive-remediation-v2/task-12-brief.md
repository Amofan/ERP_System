### Task 12: 完成 Header 行为、可访问名和统一 busy/disabled 状态

**Files:**
- Modify: `erp-web/src/components/layout/AppHeader.vue`
- Modify: `erp-web/src/components/layout/AppSidebar.vue`
- Modify: `erp-web/src/router/index.ts`
- Modify: `erp-web/src/stores/auth.ts`
- Modify: `erp-web/src/api/adapter.ts`
- Modify: `erp-web/src/components/common/BusinessTablePage.vue`
- Modify: `erp-web/src/components/common/RecordDrawer.vue`
- Modify: `erp-web/src/views/finance/receivables.vue`
- Modify: `erp-web/src/views/reports/sales.vue`
- Create: `erp-web/tests/accessibility-and-busy.test.ts`
- Extend: `erp-web/e2e/visual-matrix.spec.ts`

**Required behavior:**

- 折叠侧栏按钮、搜索按钮、通知按钮、全屏按钮和用户菜单均有稳定中文 accessible name。
- Header 全局搜索不再只弹消息：输入关键字后展示可访问路由结果，选择后跳转对应页面；未匹配展示 Empty，不伪造业务记录搜索。
- 用户菜单真实支持“个人信息摘要”“修改密码”和“退出登录”；修改密码复用现有 `/api/auth/change-password`，不扩展没有后端契约的资料编辑。
- 通知若没有后端数据，明确显示空列表，不显示静态未读数字。
- 所有保存、删除、状态动作、导出、收款按钮在请求中 disabled/loading，防止重复提交。
- 应收统计使用 Skeleton/Error；报表 details 使用 EmptyState。

- [ ] **Step 1: 写 accessible name 失败测试**

按 role/name 查询所有 icon-only button；断言可通过键盘 Tab 聚焦，Enter/Space 触发预期行为。

- [ ] **Step 2: 写 Header 搜索失败测试**

输入“销售订单”，断言出现 `/sales/orders` 结果并可跳转；输入不存在文字，断言显示“暂无匹配页面”，不只弹 `ElMessage`。

- [ ] **Step 3: 写 busy 双击失败测试**

对保存、删除、审核、导出、收款各模拟 pending Promise，快速点击两次，断言 adapter 只调用一次。

- [ ] **Step 4: 运行失败测试**

```powershell
cd erp-web
npm test -- --run tests/accessibility-and-busy.test.ts
```

Expected: FAIL，当前部分图标缺名、Header 为消息占位、并发状态不完整。

- [ ] **Step 5: 实现路由级全局搜索**

搜索索引来自 router meta 和菜单配置，返回页面标题、模块名和 route；不引入后端全文检索，不改变原型头部尺寸。

- [ ] **Step 6: 实现请求级 busy map**

通用页按 `actionKey:recordId` 保存 in-flight 状态，抽屉按 save 保存，导出按页面保存；`try/finally` 必须恢复。

- [ ] **Step 7: 补齐 Loading/Empty/Error**

应收统计请求失败显示可重试 alert；报表明细 total 0 使用 `EmptyState`；所有 loading 占位保持固定高度，避免布局跳动。

- [ ] **Step 8: 验证可用性**

```powershell
cd erp-web
npm test -- --run tests/accessibility-and-busy.test.ts
npx playwright test e2e/visual-matrix.spec.ts -g 'names|keyboard|actions'
```

Expected: PASS；无重复请求，关键控件都有稳定名称和键盘路径。

---

## Phase 5: 补齐真实 API 浏览器闭环

