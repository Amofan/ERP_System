### Task 13: 为七类缺失业务增加 real-adapter E2E

**Files:**
- Modify: `erp-web/e2e/real-adapter.spec.ts`
- Create: `erp-web/e2e/fixtures/real-api.ts`
- Modify: `erp-web/playwright.real.config.ts`
- Modify: `erp-server/src/test/resources/data-test.sql`

**Isolation:**

- 继续使用 H2-backed real API profile，不写当前持久 MySQL。
- suite 保持 `mode: 'serial'`。
- 每条测试使用时间戳/随机短后缀生成唯一业务名，并在测试结束后通过已存在的安全 API 清理；无法清理的状态记录由测试 profile 重启销毁。
- monitor 收集 pageerror、console error 和意外 4xx/5xx；预期错误必须在断言窗口内显式豁免。

- [ ] **Step 1: 抽取登录、监控和唯一数据 fixture**

```ts
export async function loginAs(page: Page, role: 'admin' | 'report_viewer'): Promise<void>
export function monitorUnexpectedIssues(page: Page): IssueMonitor
export function uniqueName(prefix: string): string
```

- [ ] **Step 2: 增加采购审核/收货流程**

新增采购单，刷新后仍存在；审核到 `PENDING_RECEIVE`，收货到 `RECEIVED`；第二次收货被拒绝且状态不变。

- [ ] **Step 3: 增加库存入库/出库流程**

记录初始可用库存，入库 3、出库 2、刷新后精确增加 1；尝试超额出库，断言错误且数量不变。

- [ ] **Step 4: 增加生产全状态流程**

新增 -> 下达 -> 开始 -> 暂停 -> 恢复 -> 完成；每一步刷新并断言只显示当前允许的按钮，完成后编辑/删除/动作均隐藏。

- [ ] **Step 5: 增加应收 0.01 收款流程**

选择未收金额至少 1 的账款，收款 0.01，刷新后 received 增加 0.01、outstanding 减少 0.01；超额收款返回业务错误且数值不变。

- [ ] **Step 6: 增加客户和供应商流程**

分别新增、编辑、停用、启用、刷新；对已被业务单据引用的记录删除，断言 409 文案和记录仍存在。

- [ ] **Step 7: 增加用户角色/状态/密码流程**

使用两个独立 browser context：管理员 context 创建角色为 `REPORT_VIEWER` 的用户，用户 context 登录后只能看到 Dashboard/报表；管理员停用该用户后，用户 context 的旧 token 下一次 API 请求必须失效；管理员重置密码后再用新 context 和默认密码登录成功。保持单角色行为。

- [ ] **Step 8: 增加标签与动态 Lookup 断言**

新建客户/供应商后打开相应订单抽屉，断言无需重新构建即可出现在 options；查看详情断言显示名称而不是 ID。

- [ ] **Step 9: 串行运行 real E2E**

```powershell
cd erp-web
npm run test:e2e:real
```

Expected: 全部通过；七类流程均有 create/change/reload/error-path 证据，unexpected issues 为空。

---

## Phase 6: 十页高保真视觉验收

