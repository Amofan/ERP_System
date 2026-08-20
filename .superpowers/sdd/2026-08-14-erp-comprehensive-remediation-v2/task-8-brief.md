### Task 8: 完成销售报表契约、SQL 分页、分类一致性和精确导出路由

**Files:**
- Modify: `erp-server/src/main/java/com/example/erp/reports/service/impl/SalesReportServiceImpl.java`
- Modify: `erp-server/src/main/java/com/example/erp/reports/controller/SalesReportController.java`
- Modify: `erp-server/src/main/java/com/example/erp/export/ExcelExportService.java`
- Create: `erp-server/src/test/java/com/example/erp/reports/SalesReportIntegrationTest.java`
- Modify: `erp-web/src/api/adapter.ts`
- Modify: `erp-web/src/views/reports/sales.vue`
- Modify: `erp-web/src/mock/service.ts`
- Modify: `erp-web/src/mock/seed.ts`
- Create: `erp-web/tests/sales-report.test.ts`
- Extend: `erp-web/tests/mock-service.test.ts`
- Extend: `erp-web/e2e/real-adapter.spec.ts`

**Contracts:**

```text
GET /api/reports/sales/summary
GET /api/reports/sales/trend
GET /api/reports/sales/category
GET /api/reports/sales/customer-top
GET /api/reports/sales/details?page=1&pageSize=10
GET /api/reports/sales/export
```

`/api/export/reports` 保留兼容，不删除；两个导出路由调用同一个 `ExcelExportService.export("reports", query)`。

前端契约固定为：

```ts
export interface SalesReportQuery {
  startDate?: string
  endDate?: string
  customerId?: number
  customer?: string
  category?: string
  salespersonId?: number
  page: number
  pageSize: number
}

export interface SalesReportData {
  summary: SalesReportSummary
  trend: SalesTrendPoint[]
  category: CategorySales[]
  customerTop: CustomerSalesRank[]
  details: PageResult<SalesReportDetail>
}
```

- [ ] **Step 1: 写报表契约失败测试**

断言四个可见 KPI 字段、两个扩展字段、趋势 sales/cost 字段、精确 export 路由权限和文件类型。

- [ ] **Step 2: 写 SQL 分页失败测试**

插入 105 个不同月份的分组数据，请求 page 11/pageSize 10，断言 total 为 105、records 为最后 5 组；空过滤返回 total 0、records 空数组。随后导出同一筛选，断言工作簿包含 105 条数据行，证明不受旧的 100 组上限影响。

- [ ] **Step 3: 运行后端失败测试**

```powershell
cd erp-server
mvn -Dtest=SalesReportIntegrationTest test
```

Expected: FAIL，当前 details 先加载所有分组再内存分页，精确 export 路由不存在。

- [ ] **Step 4: 实现数据库分页**

使用同一套过滤 CTE/子查询分别执行 count 和 records 查询，records 查询带参数化 `LIMIT ? OFFSET ?`；不得先把全部月份装入 Java 列表。

- [ ] **Step 5: 增加精确导出路由**

Controller 返回 `ResponseEntity<byte[]>`，权限保持 `reports:sales:view`，文件名固定 `销售报表.xlsx`，Content-Type 为 XLSX。

- [ ] **Step 6: 写前端分页和 Empty 失败测试**

测试筛选改变时 page 重置为 1、pageSize 改变重新加载、翻到 page 2 传正确参数、total 0 展示共享 `EmptyState`。

- [ ] **Step 7: 修复 Mock 分类语义**

Mock seed 与 UI/真实数据统一使用库存当前实际分类值；测试可见的每一个分类选项都至少能返回同名 category 结果，不允许 `电子产品` 与 `电子元器件` 混用。

- [ ] **Step 8: 保持原型可见结构**

报表只渲染四张固定 KPI 卡，趋势只渲染 `salesAmount` 柱和 `costAmount` 线；详情表增加 Element Plus pagination 和 EmptyState，不新增第五/第六 KPI 卡。

- [ ] **Step 9: 验证报表**

```powershell
cd erp-server
mvn -Dtest=SalesReportIntegrationTest test
cd ../erp-web
npm test -- --run tests/sales-report.test.ts tests/mock-service.test.ts
npx playwright test -c playwright.real.config.ts -g 'report'
```

Expected: PASS；page 2、empty、category、四 KPI、趋势和精确下载路由全部有证据。
