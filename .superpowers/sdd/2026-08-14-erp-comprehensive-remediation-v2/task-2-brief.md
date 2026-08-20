### Task 2: 将 Dashboard 和销售报表从 Map 改为类型化 VO

**Files:**
- Create: `erp-server/src/main/java/com/example/erp/dashboard/vo/DashboardSummaryVO.java`
- Create: `erp-server/src/main/java/com/example/erp/dashboard/vo/DashboardTrendPointVO.java`
- Create: `erp-server/src/main/java/com/example/erp/dashboard/vo/ProductSalesRatioVO.java`
- Create: `erp-server/src/main/java/com/example/erp/dashboard/vo/DashboardTodoVO.java`
- Create: `erp-server/src/main/java/com/example/erp/dashboard/vo/RecentDocumentVO.java`
- Create: `erp-server/src/main/java/com/example/erp/dashboard/vo/InventoryAlertVO.java`
- Create: `erp-server/src/main/java/com/example/erp/reports/vo/SalesReportSummaryVO.java`
- Create: `erp-server/src/main/java/com/example/erp/reports/vo/SalesTrendPointVO.java`
- Create: `erp-server/src/main/java/com/example/erp/reports/vo/CategorySalesVO.java`
- Create: `erp-server/src/main/java/com/example/erp/reports/vo/CustomerSalesRankVO.java`
- Create: `erp-server/src/main/java/com/example/erp/reports/vo/SalesReportDetailVO.java`
- Modify: `erp-server/src/main/java/com/example/erp/dashboard/controller/DashboardController.java`
- Modify: `erp-server/src/main/java/com/example/erp/dashboard/service/DashboardService.java`
- Modify: `erp-server/src/main/java/com/example/erp/dashboard/service/impl/DashboardServiceImpl.java`
- Modify: `erp-server/src/main/java/com/example/erp/reports/controller/SalesReportController.java`
- Modify: `erp-server/src/main/java/com/example/erp/reports/service/SalesReportService.java`
- Modify: `erp-server/src/main/java/com/example/erp/reports/service/impl/SalesReportServiceImpl.java`
- Create: `erp-server/src/test/java/com/example/erp/contract/DashboardReportContractIntegrationTest.java`
- Create: `erp-web/src/types/dashboard.ts`
- Create: `erp-web/src/types/reports.ts`

**Produces:**

```java
Result<DashboardSummaryVO>
Result<List<DashboardTrendPointVO>>
Result<List<ProductSalesRatioVO>>
Result<List<DashboardTodoVO>>
Result<List<RecentDocumentVO>>
Result<List<InventoryAlertVO>>
Result<SalesReportSummaryVO>
Result<List<SalesTrendPointVO>>
Result<List<CategorySalesVO>>
Result<List<CustomerSalesRankVO>>
Result<PageResult<SalesReportDetailVO>>
```

`DashboardSummaryVO` 的最终字段固定为：

```java
public record DashboardSummaryVO(
    BigDecimal salesOrderAmount,
    BigDecimal purchaseOrderAmount,
    BigDecimal inventoryValue,
    BigDecimal receivableAmount,
    BigDecimal payableAmount,
    long productionOrderCount,
    BigDecimal salesMoM,
    boolean salesMoMAvailable,
    BigDecimal purchaseMoM,
    boolean purchaseMoMAvailable,
    BigDecimal inventoryMoM,
    boolean inventoryMoMAvailable,
    BigDecimal receivableMoM,
    boolean receivableMoMAvailable,
    BigDecimal payableMoM,
    boolean payableMoMAvailable,
    BigDecimal productionMoM,
    boolean productionMoMAvailable
) {}
```

Dashboard 趋势点固定为 `month/value`，产品占比和待办固定为 `name/value`、`label/count/color`；最新单据和库存预警使用具名字段，不放任意 metadata map。

`SalesReportSummaryVO` 字段固定为：

```java
BigDecimal salesAmount;
BigDecimal costAmount;
BigDecimal grossProfit;
BigDecimal grossMargin;
long orderCount;
BigDecimal averageOrderValue;
```

- [ ] **Step 1: 写原始 Map 暴露失败测试**

测试 `/api/dashboard/*` 与 `/api/reports/sales/*` 的 JSON 字段名、数值类型和缺失字段；使用反射断言 Controller 公共方法返回签名中不存在 `Map`。

```java
assertThat(DashboardController.class.getDeclaredMethods())
    .allSatisfy(method -> assertThat(method.getGenericReturnType().getTypeName()).doesNotContain("Map"));
```

- [ ] **Step 2: 运行失败测试**

```powershell
cd erp-server
mvn -Dtest=DashboardReportContractIntegrationTest test
```

Expected: FAIL，当前 Controller 和 Service 仍返回 `Map<String,Object>`。

- [ ] **Step 3: 创建 VO 并修改 Service 接口**

每个 JDBC row mapper 直接构造对应 record；金额使用 `BigDecimal`，计数使用 `long`，日期使用 `LocalDate`，不把数值转为字符串。

- [ ] **Step 4: 修改 Controller 返回类型**

保留现有 URL、鉴权和 `Result` 包装，只改变 Java 类型边界；现有前端 JSON 字段名保持兼容。

- [ ] **Step 5: 增加前端 Dashboard/报表类型**

```ts
export interface SalesReportSummary {
  salesAmount: number
  costAmount: number
  grossProfit: number
  grossMargin: number
  orderCount: number
  averageOrderValue: number
}
```

Dashboard 类型必须包含每个环比的 `number | null` 和对应 `boolean` 可用标记，供 Task 7 使用。

- [ ] **Step 6: 验证类型化响应**

```powershell
cd erp-server
mvn -Dtest=DashboardReportContractIntegrationTest test
cd ../erp-web
npx vue-tsc -b --pretty false
```

Expected: PASS；Dashboard/报表 Controller、Service 公共签名不再包含原始 Map。


