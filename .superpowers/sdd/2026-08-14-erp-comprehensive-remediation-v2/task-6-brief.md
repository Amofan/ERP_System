### Task 6: 对齐前端校验、按钮可见性与 Mock 状态机

**Files:**
- Create: `erp-web/src/utils/validation.ts`
- Create: `erp-web/src/utils/stateMatrix.ts`
- Modify: `erp-web/src/types/common.ts`
- Modify: `erp-web/src/views/pageConfigs.ts`
- Modify: `erp-web/src/components/common/RecordDrawer.vue`
- Modify: `erp-web/src/components/common/BusinessTablePage.vue`
- Modify: `erp-web/src/mock/service.ts`
- Create: `erp-web/tests/validation.test.ts`
- Create: `erp-web/tests/state-matrix.test.ts`
- Extend: `erp-web/tests/business-table-page.test.ts`
- Extend: `erp-web/tests/mock-service.test.ts`

**Interfaces:**

```ts
export type ValidationRule =
  | { kind: 'required'; message: string }
  | { kind: 'positive'; min: number; precision?: number; message: string }
  | { kind: 'phone'; message: string }
  | { kind: 'dateAfterOrEqual'; otherKey: string; message: string }
  | { kind: 'range'; min: number; max: number; message: string }

export type RowPredicate = (row: BusinessRecord) => boolean

export interface BusinessPageConfig {
  canEdit?: boolean | RowPredicate
  canDelete?: boolean | RowPredicate
}
```

**Required validation:**

| 场景 | 浏览器规则 |
|---|---|
| 销售明细数量 | 整数，最小 1 |
| 销售单价 | 两位小数，最小 0.01 |
| 折扣 | 两位小数，0.01 到 100 |
| 销售交货日 | 不早于订单日期 |
| 采购金额 | 两位小数，最小 0.01 |
| 采购到货日 | 不早于采购日期 |
| 生产数量 | 整数，最小 1 |
| 生产结束日 | 不早于开始日 |
| 收款金额 | 两位小数，最小 0.01，最大未收金额 |
| 联系电话/用户手机号 | `^1[3-9]\d{9}$` 或允许项目已存在的座机格式 `^0\d{2,3}-?\d{7,8}$` |
| 状态 | 客户、供应商、用户只允许 `ACTIVE/DISABLED` |

**Frozen state matrix:**

| 模块 | 编辑 | 删除 | 工作流动作 |
|---|---|---|---|
| 销售 | 仅 `PENDING_REVIEW` | `PENDING_REVIEW`、`CANCELLED` | approve: `PENDING_REVIEW -> PENDING_SHIP`; ship: `APPROVED/PENDING_SHIP -> SHIPPED` |
| 采购 | 仅 `PENDING_REVIEW` | `PENDING_REVIEW`、`CANCELLED` | approve: `PENDING_REVIEW -> PENDING_RECEIVE`; receive: `APPROVED/PENDING_RECEIVE -> RECEIVED` |
| 生产 | `PENDING`、`RELEASED`、`PAUSED` | `PENDING`、`CANCELLED` | release: `PENDING -> RELEASED`; start/resume: `RELEASED/PAUSED -> IN_PROGRESS`; pause: `IN_PROGRESS -> PAUSED`; complete: `IN_PROGRESS -> COMPLETED` |
| 库存 | 无通用编辑/删除 | 无 | stock-in、stock-out；数量大于 0，出库不超过可用库存 |
| 应收 | 无通用编辑/删除 | 无 | receive；`0.01 <= amount <= outstandingAmount` |
| 客户/供应商 | 允许编辑 | 仅无业务引用时删除 | status 仅 `ACTIVE/DISABLED` |
| 用户 | 允许编辑，默认管理员受保护 | 默认管理员不可删除 | status 仅 `ACTIVE/DISABLED`，可重置密码 |

- [ ] **Step 1: 写校验失败测试**

分别覆盖 0 数量、负金额、三位小数、折扣 0/101、反向日期、0.01 收款、超额收款、错误手机号；断言 invalid 表单不调用 adapter。

- [ ] **Step 2: 写状态按钮失败测试**

为销售、采购、生产各构造每个状态，断言编辑、删除和工作流 action 的显示与冻结状态表完全一致。

- [ ] **Step 3: 写 Mock 状态失败测试**

Mock 对非法更新、删除、重复审核、重复收货、非法开始/暂停/完成和超额出库/收款返回与后端同义的错误；断言失败后记录未改变。

- [ ] **Step 4: 运行失败测试**

```powershell
cd erp-web
npm test -- --run tests/validation.test.ts tests/state-matrix.test.ts tests/business-table-page.test.ts tests/mock-service.test.ts
```

Expected: FAIL，当前仅 required 为主，edit/delete 仍是全局布尔值，Mock 部分状态放行规则不同。

- [ ] **Step 5: 实现规则转换器**

`validation.ts` 把 `ValidationRule[]` 转为 Element Plus `FormRules`；跨字段日期在任一日期变化时重新校验另一个字段。

- [ ] **Step 6: 实现唯一状态矩阵**

`pageConfigs.ts` 和 Mock 均从 `stateMatrix.ts` 导入允许状态集合；不得在组件和 Mock 各复制一套字符串数组。

- [ ] **Step 7: 修正收款输入控件**

`BusinessTablePage` 的 amount 对话框使用 `min=0.01`、`precision=2`、`step=0.01`、`max=outstandingAmount`；提交中禁用确认按钮并阻止双击。

- [ ] **Step 8: 验证校验和状态机**

```powershell
cd erp-web
npm test -- --run tests/validation.test.ts tests/state-matrix.test.ts tests/business-table-page.test.ts tests/mock-service.test.ts
npx playwright test e2e/erp.spec.ts
```

Expected: PASS；非法请求在浏览器提交前被阻止，Mock 与真实后端状态语义一致。

- [ ] **Step 9: 补齐生产状态筛选**

生产订单筛选项必须包含后端可达的 `RELEASED`，显示文案与 `StatusTag` 一致；选择后 Mock 和 real 均发送 `status=RELEASED` 并返回已下达记录。
