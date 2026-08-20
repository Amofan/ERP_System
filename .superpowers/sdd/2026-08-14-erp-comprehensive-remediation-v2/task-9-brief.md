### Task 9: 统一 Blob 导出、busy 状态和 Mock 全量过滤导出

**Files:**
- Modify: `erp-web/src/utils/request.ts`
- Modify: `erp-web/src/api/adapter.ts`
- Modify: `erp-web/src/components/common/BusinessTablePage.vue`
- Modify: `erp-web/src/views/reports/sales.vue`
- Modify: `erp-web/src/mock/service.ts`
- Create: `erp-web/tests/request.test.ts`
- Create: `erp-web/tests/export.test.ts`
- Extend: `erp-web/e2e/real-adapter.spec.ts`

**Interfaces:**

```ts
export async function requestBlob(config: AxiosRequestConfig): Promise<Blob>
```

`requestBlob` 必须复用共享 baseURL、15 秒 timeout、Authorization、401 清理/跳转和错误文案归一化；不得在 adapter 内创建第二个 Axios 实例。

- [ ] **Step 1: 写 requestBlob 失败测试**

覆盖 token header、成功 Blob、Blob 中 JSON 错误提取、timeout、401 清理 auth store 与跳转 login。

- [ ] **Step 2: 写导出 busy 失败测试**

快速点击两次导出按钮，只允许一个网络请求；请求期间按钮 disabled/loading，结束后恢复。

- [ ] **Step 3: 写 Mock 全量导出失败测试**

准备 25 条匹配记录、页面 pageSize 10，导出后断言文件包含 25 条而不是当前页 10 条，并且保留当前筛选条件。

- [ ] **Step 4: 运行失败测试**

```powershell
cd erp-web
npm test -- --run tests/request.test.ts tests/export.test.ts
```

Expected: FAIL，当前导出绕过共享 client，Mock 只序列化已加载页面。

- [ ] **Step 5: 抽取共享响应错误处理**

JSON 与 Blob 请求共同调用 token 注入、401 和 message 提取函数。若后端错误 Blob 的 Content-Type 为 JSON，先读取文本并解析 `message`。

- [ ] **Step 6: 改造 adapter 和页面按钮**

报表调用 `/api/reports/sales/export`，其他模块继续 `/api/export/{module}`；两个页面都保存 `exporting` 状态并使用 `try/finally` 恢复。

- [ ] **Step 7: 实现 Mock 全量导出**

Mock 直接复用无分页副作用的纯过滤函数取得完整匹配集合，或按合法 `pageSize=100` 循环聚合；不得传入突破统一上限的 pageSize。测试数据至少 205 条，断言导出 205 条而不是当前页或前 100 条。若继续使用 CSV，下载名必须带 `-mock.csv`，real 模式仍为 XLSX。

- [ ] **Step 8: 验证导出链路**

```powershell
cd erp-web
npm test -- --run tests/request.test.ts tests/export.test.ts
npx playwright test -c playwright.real.config.ts -g 'download'
```

Expected: PASS；每次点击只有一个请求，401/timeout 行为与 JSON 请求一致。
