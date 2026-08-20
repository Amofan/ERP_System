### Task 5: 前端接入动态 Lookup、标签显示与筛选字典

**Files:**
- Create: `erp-web/src/api/lookups.ts`
- Create: `erp-web/src/composables/useLookupOptions.ts`
- Modify: `erp-web/src/types/common.ts`
- Modify: `erp-web/src/views/pageConfigs.ts`
- Modify: `erp-web/src/components/common/RecordDrawer.vue`
- Modify: `erp-web/src/views/reports/sales.vue`
- Modify: `erp-web/src/mock/service.ts`
- Modify: `erp-web/src/mock/seed.ts`
- Create: `erp-web/tests/lookups.test.ts`
- Create: `erp-web/tests/record-drawer.test.ts`

**Interfaces:**

```ts
export type LookupKey =
  | 'customers' | 'suppliers' | 'products' | 'roles'
  | 'departments' | 'categories' | 'salespersons'

export interface FieldConfig {
  lookup?: LookupKey
  displayKey?: string
  options?: OptionItem[]
}

export async function loadLookup(key: LookupKey, keyword?: string): Promise<OptionItem[]>
```

`SysUserRequest` 的最终 Java 签名固定为：

```java
public record SysUserRequest(
    @NotBlank String username,
    @NotBlank String realName,
    @NotBlank String phone,
    @NotNull Long departmentId,
    @NotNull Long roleId,
    ActiveStatus status
) {}
```

用户表单字段固定改为 `departmentId`、`roleId`；报表筛选使用 `customerId`、`salespersonId`。客户、角色、部门、销售人员的 option `value` 均为 number，分类的 value 为 string，不允许同一字段在 Mock 模式返回 string、real 模式返回 number。

- [ ] **Step 1: 写硬编码移除失败测试**

测试 `pageConfigs.ts` 的销售客户、采购供应商、用户角色/部门字段只声明 `lookup`，不携带五条静态 options；角色返回项包含 `REPORT_VIEWER`。

- [ ] **Step 2: 写抽屉加载与错误测试**

挂载 `RecordDrawer`，打开新增销售订单时断言调用 `customers` 和 `products`；请求失败时显示字段级错误和重试按钮，不提交空 ID。

- [ ] **Step 3: 运行失败测试**

```powershell
cd erp-web
npm test -- --run tests/lookups.test.ts tests/record-drawer.test.ts
```

Expected: FAIL，当前字段仍使用静态 options。

- [ ] **Step 4: 实现无陈旧缓存的 Lookup 加载**

每次打开抽屉重新请求当前字段 lookup；同一次打开过程中复用 Promise，关闭后清除。这样主数据新建后再次打开即可看到，不引入全局缓存失效复杂度。

- [ ] **Step 5: 将查看模式从 ID 改为标签**

优先使用 Task 3 VO 中的 `customerName`、`supplierName`、`productName`、`departmentName`、`roleName`。只有标签字段确实缺失时才使用当前 lookup 映射，界面不得直接显示 `customerId=1` 一类技术值。

编辑已引用但当前已停用的客户、供应商或商品时，把 VO 中的现有 ID/标签加入一个 `disabled: true` 的本地回显项；用户可以看见原值，但不能重新选择其他停用项。加载失败时显示“名称加载失败”，不得退回显示裸 ID。

- [ ] **Step 6: 接入报表筛选项**

分类和销售人员使用 lookup；客户保留原型中的输入框外观时，使用远程建议而不是固定 select。选择建议项后发送 `customerId`，纯文本输入继续发送兼容参数 `customer`；销售人员发送 `salespersonId`，分类发送 `category`。

- [ ] **Step 7: 补齐 Mock Lookup**

Mock 必须从 `mock/seed.ts` 当前业务数据动态派生客户、供应商、商品、分类、部门、角色和销售人员；`REPORT_VIEWER` 必须存在。

- [ ] **Step 8: 验证标签与动态选项**

```powershell
cd erp-web
npm test -- --run tests/lookups.test.ts tests/record-drawer.test.ts tests/mock-service.test.ts
npx vue-tsc -b --pretty false
```

Expected: PASS；源码中不再存在五家公司和角色列表作为表单 options 的硬编码数组。
