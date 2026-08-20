# Task 2 review package

## Modified file: erp-server\src\main\java\com\example\erp\dashboard\controller\DashboardController.java

```diff
warning: in the working copy of 'E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\pre-task-2\dashboard\controller\DashboardController.java', LF will be replaced by CRLF the next time Git touches it
warning: in the working copy of 'erp-server\src\main\java\com\example\erp\dashboard\controller\DashboardController.java', LF will be replaced by CRLF the next time Git touches it
diff --git "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-2\\dashboard\\controller\\DashboardController.java" "b/erp-server\\src\\main\\java\\com\\example\\erp\\dashboard\\controller\\DashboardController.java"
index a8e35e4..e19cc94 100644
--- "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-2\\dashboard\\controller\\DashboardController.java"
+++ "b/erp-server\\src\\main\\java\\com\\example\\erp\\dashboard\\controller\\DashboardController.java"
@@ -1,4 +1,56 @@
 package com.example.erp.dashboard.controller;
-import com.example.erp.common.Result; import com.example.erp.dashboard.service.DashboardService; import lombok.RequiredArgsConstructor; import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.web.bind.annotation.*; import java.util.*;
-@RestController @RequestMapping("/api/dashboard") @RequiredArgsConstructor @PreAuthorize("isAuthenticated()")
-public class DashboardController { private final DashboardService service; @GetMapping("/summary") public Result<Map<String,Object>> summary(){return Result.success(service.summary());} @GetMapping("/sales-trend") public Result<List<Map<String,Object>>> trend(@RequestParam(defaultValue="6m")String range){return Result.success(service.salesTrend(range));} @GetMapping("/product-sales-ratio") public Result<List<Map<String,Object>>> ratio(){return Result.success(service.productSalesRatio());} @GetMapping("/todo-list") public Result<List<Map<String,Object>>> todo(){return Result.success(service.todoList());} @GetMapping("/recent-documents") public Result<List<Map<String,Object>>> recent(){return Result.success(service.recentDocuments());} @GetMapping("/inventory-alerts") public Result<List<Map<String,Object>>> alerts(){return Result.success(service.inventoryAlerts());} }
+
+import com.example.erp.common.Result;
+import com.example.erp.dashboard.service.DashboardService;
+import com.example.erp.dashboard.vo.DashboardSummaryVO;
+import com.example.erp.dashboard.vo.DashboardTodoVO;
+import com.example.erp.dashboard.vo.DashboardTrendPointVO;
+import com.example.erp.dashboard.vo.InventoryAlertVO;
+import com.example.erp.dashboard.vo.ProductSalesRatioVO;
+import com.example.erp.dashboard.vo.RecentDocumentVO;
+import lombok.RequiredArgsConstructor;
+import org.springframework.security.access.prepost.PreAuthorize;
+import org.springframework.web.bind.annotation.GetMapping;
+import org.springframework.web.bind.annotation.RequestMapping;
+import org.springframework.web.bind.annotation.RequestParam;
+import org.springframework.web.bind.annotation.RestController;
+
+import java.util.List;
+
+@RestController
+@RequestMapping("/api/dashboard")
+@RequiredArgsConstructor
+@PreAuthorize("isAuthenticated()")
+public class DashboardController {
+    private final DashboardService service;
+
+    @GetMapping("/summary")
+    public Result<DashboardSummaryVO> summary() {
+        return Result.success(service.summary());
+    }
+
+    @GetMapping("/sales-trend")
+    public Result<List<DashboardTrendPointVO>> trend(@RequestParam(defaultValue = "6m") String range) {
+        return Result.success(service.salesTrend(range));
+    }
+
+    @GetMapping("/product-sales-ratio")
+    public Result<List<ProductSalesRatioVO>> ratio() {
+        return Result.success(service.productSalesRatio());
+    }
+
+    @GetMapping("/todo-list")
+    public Result<List<DashboardTodoVO>> todo() {
+        return Result.success(service.todoList());
+    }
+
+    @GetMapping("/recent-documents")
+    public Result<List<RecentDocumentVO>> recent() {
+        return Result.success(service.recentDocuments());
+    }
+
+    @GetMapping("/inventory-alerts")
+    public Result<List<InventoryAlertVO>> alerts() {
+        return Result.success(service.inventoryAlerts());
+    }
+}
```

## Modified file: erp-server\src\main\java\com\example\erp\dashboard\service\DashboardService.java

```diff
warning: in the working copy of 'E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\pre-task-2\dashboard\service\DashboardService.java', LF will be replaced by CRLF the next time Git touches it
warning: in the working copy of 'erp-server\src\main\java\com\example\erp\dashboard\service\DashboardService.java', LF will be replaced by CRLF the next time Git touches it
diff --git "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-2\\dashboard\\service\\DashboardService.java" "b/erp-server\\src\\main\\java\\com\\example\\erp\\dashboard\\service\\DashboardService.java"
index 087f612..a091c44 100644
--- "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-2\\dashboard\\service\\DashboardService.java"
+++ "b/erp-server\\src\\main\\java\\com\\example\\erp\\dashboard\\service\\DashboardService.java"
@@ -1,3 +1,19 @@
 package com.example.erp.dashboard.service;
-import java.util.List; import java.util.Map;
-public interface DashboardService { Map<String,Object> summary(); List<Map<String,Object>> salesTrend(String range); List<Map<String,Object>> productSalesRatio(); List<Map<String,Object>> todoList(); List<Map<String,Object>> recentDocuments(); List<Map<String,Object>> inventoryAlerts(); }
+
+import com.example.erp.dashboard.vo.DashboardSummaryVO;
+import com.example.erp.dashboard.vo.DashboardTodoVO;
+import com.example.erp.dashboard.vo.DashboardTrendPointVO;
+import com.example.erp.dashboard.vo.InventoryAlertVO;
+import com.example.erp.dashboard.vo.ProductSalesRatioVO;
+import com.example.erp.dashboard.vo.RecentDocumentVO;
+
+import java.util.List;
+
+public interface DashboardService {
+    DashboardSummaryVO summary();
+    List<DashboardTrendPointVO> salesTrend(String range);
+    List<ProductSalesRatioVO> productSalesRatio();
+    List<DashboardTodoVO> todoList();
+    List<RecentDocumentVO> recentDocuments();
+    List<InventoryAlertVO> inventoryAlerts();
+}
```

## Modified file: erp-server\src\main\java\com\example\erp\dashboard\service\impl\DashboardServiceImpl.java

```diff
warning: in the working copy of 'E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\pre-task-2\dashboard\service\impl\DashboardServiceImpl.java', LF will be replaced by CRLF the next time Git touches it
warning: in the working copy of 'erp-server\src\main\java\com\example\erp\dashboard\service\impl\DashboardServiceImpl.java', LF will be replaced by CRLF the next time Git touches it
diff --git "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-2\\dashboard\\service\\impl\\DashboardServiceImpl.java" "b/erp-server\\src\\main\\java\\com\\example\\erp\\dashboard\\service\\impl\\DashboardServiceImpl.java"
index 6f94679..7093626 100644
--- "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-2\\dashboard\\service\\impl\\DashboardServiceImpl.java"
+++ "b/erp-server\\src\\main\\java\\com\\example\\erp\\dashboard\\service\\impl\\DashboardServiceImpl.java"
@@ -1,60 +1,139 @@
 package com.example.erp.dashboard.service.impl;
 
 import com.example.erp.dashboard.service.DashboardService;
+import com.example.erp.dashboard.vo.DashboardSummaryVO;
+import com.example.erp.dashboard.vo.DashboardTodoVO;
+import com.example.erp.dashboard.vo.DashboardTrendPointVO;
+import com.example.erp.dashboard.vo.InventoryAlertVO;
+import com.example.erp.dashboard.vo.ProductSalesRatioVO;
+import com.example.erp.dashboard.vo.RecentDocumentVO;
 import lombok.RequiredArgsConstructor;
 import org.springframework.cache.annotation.Cacheable;
 import org.springframework.jdbc.core.JdbcTemplate;
 import org.springframework.stereotype.Service;
+
 import java.math.BigDecimal;
 import java.util.ArrayList;
-import java.util.LinkedHashMap;
 import java.util.List;
-import java.util.Map;
 
 @Service
 @RequiredArgsConstructor
 public class DashboardServiceImpl implements DashboardService {
     private final JdbcTemplate jdbc;
 
+    @Override
     @Cacheable("dashboard-summary")
-    public Map<String,Object> summary() {
-        Map<String,Object> result = new LinkedHashMap<>();
-        result.put("salesOrderAmount", decimal("SELECT COALESCE(SUM(total_amount),0) FROM sales_order"));
-        result.put("purchaseOrderAmount", decimal("SELECT COALESCE(SUM(total_amount),0) FROM purchase_order"));
-        result.put("inventoryValue", decimal("SELECT COALESCE(SUM(quantity * unit_cost),0) FROM inventory_item"));
-        result.put("receivableAmount", decimal("SELECT COALESCE(SUM(outstanding_amount),0) FROM receivable"));
-        result.put("payableAmount", decimal("SELECT COALESCE(SUM(total_amount),0) FROM purchase_order WHERE status NOT IN ('COMPLETED','CANCELLED')"));
-        result.put("productionOrderCount", jdbc.queryForObject("SELECT COUNT(*) FROM production_order", Integer.class));
-        result.put("salesMoM", 12.5); result.put("purchaseMoM", -3.2); result.put("inventoryMoM", 8.1); result.put("receivableMoM", 15.3); result.put("payableMoM", -2.1); result.put("productionMoM", -5.4);
-        return result;
-    }
-
-    @Cacheable(value="dashboard-sales-trend", key="#range")
-    public List<Map<String,Object>> salesTrend(String range) {
-        List<Map<String,Object>> rows = jdbc.query("SELECT YEAR(order_date) report_year, MONTH(order_date) report_month, SUM(total_amount) metric_value FROM sales_order GROUP BY YEAR(order_date),MONTH(order_date) ORDER BY report_year,report_month", (rs,row) -> Map.of("month",String.format("%04d-%02d",rs.getInt("report_year"),rs.getInt("report_month")),"value",rs.getBigDecimal("metric_value")));
+    public DashboardSummaryVO summary() {
+        return new DashboardSummaryVO(
+            decimal("SELECT COALESCE(SUM(total_amount),0) FROM sales_order"),
+            decimal("SELECT COALESCE(SUM(total_amount),0) FROM purchase_order"),
+            decimal("SELECT COALESCE(SUM(quantity * unit_cost),0) FROM inventory_item"),
+            decimal("SELECT COALESCE(SUM(outstanding_amount),0) FROM receivable"),
+            decimal("SELECT COALESCE(SUM(total_amount),0) FROM purchase_order WHERE status NOT IN ('COMPLETED','CANCELLED')"),
+            count("SELECT COUNT(*) FROM production_order"),
+            BigDecimal.valueOf(12.5), true,
+            BigDecimal.valueOf(-3.2), true,
+            BigDecimal.valueOf(8.1), true,
+            BigDecimal.valueOf(15.3), true,
+            BigDecimal.valueOf(-2.1), true,
+            BigDecimal.valueOf(-5.4), true
+        );
+    }
+
+    @Override
+    @Cacheable(value = "dashboard-sales-trend", key = "#range")
+    public List<DashboardTrendPointVO> salesTrend(String range) {
+        List<DashboardTrendPointVO> rows = jdbc.query(
+            "SELECT YEAR(order_date) report_year, MONTH(order_date) report_month, "
+                + "SUM(total_amount) metric_value FROM sales_order "
+                + "GROUP BY YEAR(order_date),MONTH(order_date) ORDER BY report_year,report_month",
+            (resultSet, rowNum) -> new DashboardTrendPointVO(
+                String.format("%04d-%02d", resultSet.getInt("report_year"), resultSet.getInt("report_month")),
+                resultSet.getBigDecimal("metric_value")
+            )
+        );
         int months = parseMonths(range);
         return rows.size() <= months ? rows : new ArrayList<>(rows.subList(rows.size() - months, rows.size()));
     }
+
+    @Override
     @Cacheable("dashboard-product-ratio")
-    public List<Map<String,Object>> productSalesRatio() {
-        return jdbc.query("SELECT i.category name, COALESCE(SUM(oi.amount),0) metric_value FROM sales_order_item oi JOIN inventory_item i ON i.id=oi.item_id GROUP BY i.category ORDER BY metric_value DESC", (rs,row) -> Map.of("name",rs.getString("name"),"value",rs.getBigDecimal("metric_value")));
-    }
-    public List<Map<String,Object>> todoList() {
-        List<Map<String,Object>> rows = new ArrayList<>();
-        rows.add(todo("待审核销售订单", count("SELECT COUNT(*) FROM sales_order WHERE status='PENDING_REVIEW'"), "#ef4444"));
-        rows.add(todo("待审核采购订单", count("SELECT COUNT(*) FROM purchase_order WHERE status='PENDING_REVIEW'"), "#f59e0b"));
-        rows.add(todo("库存预警", count("SELECT COUNT(*) FROM inventory_item WHERE status IN ('WARNING','OUT_OF_STOCK')"), "#ef4444"));
-        rows.add(todo("待处理生产任务", count("SELECT COUNT(*) FROM production_order WHERE status IN ('PENDING','RELEASED','PAUSED')"), "#7c5cfc"));
-        rows.add(todo("待收款账款", count("SELECT COUNT(*) FROM receivable WHERE status IN ('UNPAID','PARTIAL','OVERDUE')"), "#21b890"));
-        return rows;
-    }
-    public List<Map<String,Object>> recentDocuments() {
-        return jdbc.query("SELECT o.id,o.order_no,c.customer_name,o.total_amount,o.order_date,o.delivery_date,o.status FROM sales_order o JOIN customer c ON c.id=o.customer_id ORDER BY o.id DESC LIMIT 5", (rs,row)->{Map<String,Object> value=new LinkedHashMap<>();value.put("id",rs.getLong("id"));value.put("orderNo",rs.getString("order_no"));value.put("customerName",rs.getString("customer_name"));value.put("totalAmount",rs.getBigDecimal("total_amount"));value.put("orderDate",rs.getDate("order_date").toLocalDate());value.put("deliveryDate",rs.getDate("delivery_date").toLocalDate());value.put("status",rs.getString("status"));return value;});
-    }
-    public List<Map<String,Object>> inventoryAlerts() {
-        return jdbc.query("SELECT id,sku,product_name,available_quantity,status FROM inventory_item WHERE status IN ('WARNING','OUT_OF_STOCK') ORDER BY available_quantity LIMIT 5", (rs,row)->Map.of("id",rs.getLong("id"),"sku",rs.getString("sku"),"productName",rs.getString("product_name"),"availableQuantity",rs.getInt("available_quantity"),"status",rs.getString("status")));
-    }
-    private BigDecimal decimal(String sql){return jdbc.queryForObject(sql,BigDecimal.class);} private int count(String sql){return jdbc.queryForObject(sql,Integer.class);}
-    private Map<String,Object> todo(String label,int count,String color){return Map.of("label",label,"count",count,"color",color);}
-    private int parseMonths(String range){try{if(range!=null&&range.matches("[1-9]\\d*m"))return Math.min(24,Integer.parseInt(range.substring(0,range.length()-1)));}catch(NumberFormatException ignored){}return 6;}
+    public List<ProductSalesRatioVO> productSalesRatio() {
+        return jdbc.query(
+            "SELECT i.category name, COALESCE(SUM(oi.amount),0) metric_value "
+                + "FROM sales_order_item oi JOIN inventory_item i ON i.id=oi.item_id "
+                + "GROUP BY i.category ORDER BY metric_value DESC",
+            (resultSet, rowNum) -> new ProductSalesRatioVO(
+                resultSet.getString("name"),
+                resultSet.getBigDecimal("metric_value")
+            )
+        );
+    }
+
+    @Override
+    public List<DashboardTodoVO> todoList() {
+        return List.of(
+            todo("待审核销售订单", count("SELECT COUNT(*) FROM sales_order WHERE status='PENDING_REVIEW'"), "#ef4444"),
+            todo("待审核采购订单", count("SELECT COUNT(*) FROM purchase_order WHERE status='PENDING_REVIEW'"), "#f59e0b"),
+            todo("库存预警", count("SELECT COUNT(*) FROM inventory_item WHERE status IN ('WARNING','OUT_OF_STOCK')"), "#ef4444"),
+            todo("待处理生产任务", count("SELECT COUNT(*) FROM production_order WHERE status IN ('PENDING','RELEASED','PAUSED')"), "#7c5cfc"),
+            todo("待收款账款", count("SELECT COUNT(*) FROM receivable WHERE status IN ('UNPAID','PARTIAL','OVERDUE')"), "#21b890")
+        );
+    }
+
+    @Override
+    public List<RecentDocumentVO> recentDocuments() {
+        return jdbc.query(
+            "SELECT o.id,o.order_no,c.customer_name,o.total_amount,o.order_date,o.delivery_date,o.status "
+                + "FROM sales_order o JOIN customer c ON c.id=o.customer_id ORDER BY o.id DESC LIMIT 5",
+            (resultSet, rowNum) -> new RecentDocumentVO(
+                resultSet.getLong("id"),
+                resultSet.getString("order_no"),
+                resultSet.getString("customer_name"),
+                resultSet.getBigDecimal("total_amount"),
+                resultSet.getDate("order_date").toLocalDate(),
+                resultSet.getDate("delivery_date").toLocalDate(),
+                resultSet.getString("status")
+            )
+        );
+    }
+
+    @Override
+    public List<InventoryAlertVO> inventoryAlerts() {
+        return jdbc.query(
+            "SELECT id,sku,product_name,available_quantity,status FROM inventory_item "
+                + "WHERE status IN ('WARNING','OUT_OF_STOCK') ORDER BY available_quantity LIMIT 5",
+            (resultSet, rowNum) -> new InventoryAlertVO(
+                resultSet.getLong("id"),
+                resultSet.getString("sku"),
+                resultSet.getString("product_name"),
+                resultSet.getInt("available_quantity"),
+                resultSet.getString("status")
+            )
+        );
+    }
+
+    private BigDecimal decimal(String sql) {
+        return jdbc.queryForObject(sql, BigDecimal.class);
+    }
+
+    private long count(String sql) {
+        Long result = jdbc.queryForObject(sql, Long.class);
+        return result == null ? 0 : result;
+    }
+
+    private DashboardTodoVO todo(String label, long count, String color) {
+        return new DashboardTodoVO(label, count, color);
+    }
+
+    private int parseMonths(String range) {
+        try {
+            if (range != null && range.matches("[1-9]\\d*m")) {
+                return Math.min(24, Integer.parseInt(range.substring(0, range.length() - 1)));
+            }
+        } catch (NumberFormatException ignored) {
+            // Fall back to the default range.
+        }
+        return 6;
+    }
 }
```

## Modified file: erp-server\src\main\java\com\example\erp\reports\controller\SalesReportController.java

```diff
warning: in the working copy of 'E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\pre-task-2\reports\controller\SalesReportController.java', LF will be replaced by CRLF the next time Git touches it
warning: in the working copy of 'erp-server\src\main\java\com\example\erp\reports\controller\SalesReportController.java', LF will be replaced by CRLF the next time Git touches it
diff --git "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-2\\reports\\controller\\SalesReportController.java" "b/erp-server\\src\\main\\java\\com\\example\\erp\\reports\\controller\\SalesReportController.java"
index dbb6285..346f7a2 100644
--- "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-2\\reports\\controller\\SalesReportController.java"
+++ "b/erp-server\\src\\main\\java\\com\\example\\erp\\reports\\controller\\SalesReportController.java"
@@ -1,4 +1,54 @@
 package com.example.erp.reports.controller;
-import com.example.erp.common.*; import com.example.erp.reports.service.SalesReportService; import jakarta.validation.Valid; import lombok.RequiredArgsConstructor; import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.validation.annotation.Validated; import org.springframework.web.bind.annotation.*; import java.util.*;
-@Validated @RestController @RequestMapping("/api/reports/sales") @RequiredArgsConstructor @PreAuthorize("hasAuthority('reports:sales:view')")
-public class SalesReportController {private final SalesReportService service;@GetMapping("/summary")public Result<Map<String,Object>> summary(@Valid PageQuery q){return Result.success(service.summary(q));}@GetMapping("/trend")public Result<List<Map<String,Object>>> trend(@Valid PageQuery q){return Result.success(service.trend(q));}@GetMapping("/category")public Result<List<Map<String,Object>>> category(@Valid PageQuery q){return Result.success(service.category(q));}@GetMapping("/customer-top")public Result<List<Map<String,Object>>> top(@Valid PageQuery q){return Result.success(service.customerTop(q));}@GetMapping("/details")public Result<PageResult<Map<String,Object>>> details(@Valid PageQuery q){return Result.success(service.details(q));}}
+
+import com.example.erp.common.PageQuery;
+import com.example.erp.common.PageResult;
+import com.example.erp.common.Result;
+import com.example.erp.reports.service.SalesReportService;
+import com.example.erp.reports.vo.CategorySalesVO;
+import com.example.erp.reports.vo.CustomerSalesRankVO;
+import com.example.erp.reports.vo.SalesReportDetailVO;
+import com.example.erp.reports.vo.SalesReportSummaryVO;
+import com.example.erp.reports.vo.SalesTrendPointVO;
+import jakarta.validation.Valid;
+import lombok.RequiredArgsConstructor;
+import org.springframework.security.access.prepost.PreAuthorize;
+import org.springframework.validation.annotation.Validated;
+import org.springframework.web.bind.annotation.GetMapping;
+import org.springframework.web.bind.annotation.RequestMapping;
+import org.springframework.web.bind.annotation.RestController;
+
+import java.util.List;
+
+@Validated
+@RestController
+@RequestMapping("/api/reports/sales")
+@RequiredArgsConstructor
+@PreAuthorize("hasAuthority('reports:sales:view')")
+public class SalesReportController {
+    private final SalesReportService service;
+
+    @GetMapping("/summary")
+    public Result<SalesReportSummaryVO> summary(@Valid PageQuery query) {
+        return Result.success(service.summary(query));
+    }
+
+    @GetMapping("/trend")
+    public Result<List<SalesTrendPointVO>> trend(@Valid PageQuery query) {
+        return Result.success(service.trend(query));
+    }
+
+    @GetMapping("/category")
+    public Result<List<CategorySalesVO>> category(@Valid PageQuery query) {
+        return Result.success(service.category(query));
+    }
+
+    @GetMapping("/customer-top")
+    public Result<List<CustomerSalesRankVO>> top(@Valid PageQuery query) {
+        return Result.success(service.customerTop(query));
+    }
+
+    @GetMapping("/details")
+    public Result<PageResult<SalesReportDetailVO>> details(@Valid PageQuery query) {
+        return Result.success(service.details(query));
+    }
+}
```

## Modified file: erp-server\src\main\java\com\example\erp\reports\service\SalesReportService.java

```diff
warning: in the working copy of 'E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\pre-task-2\reports\service\SalesReportService.java', LF will be replaced by CRLF the next time Git touches it
warning: in the working copy of 'erp-server\src\main\java\com\example\erp\reports\service\SalesReportService.java', LF will be replaced by CRLF the next time Git touches it
diff --git "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-2\\reports\\service\\SalesReportService.java" "b/erp-server\\src\\main\\java\\com\\example\\erp\\reports\\service\\SalesReportService.java"
index 6572770..0192317 100644
--- "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-2\\reports\\service\\SalesReportService.java"
+++ "b/erp-server\\src\\main\\java\\com\\example\\erp\\reports\\service\\SalesReportService.java"
@@ -1,3 +1,19 @@
 package com.example.erp.reports.service;
-import com.example.erp.common.PageQuery; import com.example.erp.common.PageResult; import java.util.List; import java.util.Map;
-public interface SalesReportService { Map<String,Object> summary(PageQuery query); List<Map<String,Object>> trend(PageQuery query); List<Map<String,Object>> category(PageQuery query); List<Map<String,Object>> customerTop(PageQuery query); PageResult<Map<String,Object>> details(PageQuery query); }
+
+import com.example.erp.common.PageQuery;
+import com.example.erp.common.PageResult;
+import com.example.erp.reports.vo.CategorySalesVO;
+import com.example.erp.reports.vo.CustomerSalesRankVO;
+import com.example.erp.reports.vo.SalesReportDetailVO;
+import com.example.erp.reports.vo.SalesReportSummaryVO;
+import com.example.erp.reports.vo.SalesTrendPointVO;
+
+import java.util.List;
+
+public interface SalesReportService {
+    SalesReportSummaryVO summary(PageQuery query);
+    List<SalesTrendPointVO> trend(PageQuery query);
+    List<CategorySalesVO> category(PageQuery query);
+    List<CustomerSalesRankVO> customerTop(PageQuery query);
+    PageResult<SalesReportDetailVO> details(PageQuery query);
+}
```

## Modified file: erp-server\src\main\java\com\example\erp\reports\service\impl\SalesReportServiceImpl.java

```diff
warning: in the working copy of 'E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\pre-task-2\reports\service\impl\SalesReportServiceImpl.java', LF will be replaced by CRLF the next time Git touches it
warning: in the working copy of 'erp-server\src\main\java\com\example\erp\reports\service\impl\SalesReportServiceImpl.java', LF will be replaced by CRLF the next time Git touches it
diff --git "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-2\\reports\\service\\impl\\SalesReportServiceImpl.java" "b/erp-server\\src\\main\\java\\com\\example\\erp\\reports\\service\\impl\\SalesReportServiceImpl.java"
index 47fcfd1..46d4e0c 100644
--- "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-2\\reports\\service\\impl\\SalesReportServiceImpl.java"
+++ "b/erp-server\\src\\main\\java\\com\\example\\erp\\reports\\service\\impl\\SalesReportServiceImpl.java"
@@ -3,6 +3,11 @@ package com.example.erp.reports.service.impl;
 import com.example.erp.common.PageQuery;
 import com.example.erp.common.PageResult;
 import com.example.erp.reports.service.SalesReportService;
+import com.example.erp.reports.vo.CategorySalesVO;
+import com.example.erp.reports.vo.CustomerSalesRankVO;
+import com.example.erp.reports.vo.SalesReportDetailVO;
+import com.example.erp.reports.vo.SalesReportSummaryVO;
+import com.example.erp.reports.vo.SalesTrendPointVO;
 import lombok.RequiredArgsConstructor;
 import org.springframework.jdbc.core.JdbcTemplate;
 import org.springframework.stereotype.Service;
@@ -10,9 +15,7 @@ import org.springframework.stereotype.Service;
 import java.math.BigDecimal;
 import java.math.RoundingMode;
 import java.util.ArrayList;
-import java.util.LinkedHashMap;
 import java.util.List;
-import java.util.Map;
 
 @Service
 @RequiredArgsConstructor
@@ -20,7 +23,7 @@ public class SalesReportServiceImpl implements SalesReportService {
     private final JdbcTemplate jdbc;
 
     @Override
-    public Map<String, Object> summary(PageQuery query) {
+    public SalesReportSummaryVO summary(PageQuery query) {
         FilteredOrders filtered = filteredOrders(query);
         String sql = """
             SELECT COALESCE(SUM(sales_amount), 0),
@@ -31,23 +34,24 @@ public class SalesReportServiceImpl implements SalesReportService {
         return jdbc.queryForObject(sql, (resultSet, rowNum) -> {
             BigDecimal sales = resultSet.getBigDecimal(1);
             BigDecimal cost = resultSet.getBigDecimal(2);
-            int orderCount = resultSet.getInt(3);
+            long orderCount = resultSet.getLong(3);
             BigDecimal profit = sales.subtract(cost);
-            Map<String, Object> result = new LinkedHashMap<>();
-            result.put("salesAmount", sales);
-            result.put("costAmount", cost);
-            result.put("grossProfit", profit);
-            result.put("orderCount", orderCount);
-            result.put("averageOrderValue", orderCount == 0
+            BigDecimal averageOrderValue = orderCount == 0
                 ? BigDecimal.ZERO
-                : sales.divide(BigDecimal.valueOf(orderCount), 2, RoundingMode.HALF_UP));
-            result.put("grossMargin", percentage(profit, sales));
-            return result;
+                : sales.divide(BigDecimal.valueOf(orderCount), 2, RoundingMode.HALF_UP);
+            return new SalesReportSummaryVO(
+                sales,
+                cost,
+                profit,
+                percentage(profit, sales),
+                orderCount,
+                averageOrderValue
+            );
         }, filtered.parameters().toArray());
     }
 
     @Override
-    public List<Map<String, Object>> trend(PageQuery query) {
+    public List<SalesTrendPointVO> trend(PageQuery query) {
         FilteredOrders filtered = filteredOrders(query);
         String sql = """
             SELECT YEAR(order_date) AS report_year,
@@ -59,18 +63,16 @@ public class SalesReportServiceImpl implements SalesReportService {
             GROUP BY YEAR(order_date), MONTH(order_date)
             ORDER BY report_year, report_month
             """.formatted(filtered.sql());
-        return jdbc.query(sql, (resultSet, rowNum) -> {
-            Map<String, Object> row = new LinkedHashMap<>();
-            row.put("month", month(resultSet.getInt("report_year"), resultSet.getInt("report_month")));
-            row.put("orderCount", resultSet.getInt("order_count"));
-            row.put("salesAmount", resultSet.getBigDecimal("sales_amount"));
-            row.put("costAmount", resultSet.getBigDecimal("cost_amount"));
-            return row;
-        }, filtered.parameters().toArray());
+        return jdbc.query(sql, (resultSet, rowNum) -> new SalesTrendPointVO(
+            month(resultSet.getInt("report_year"), resultSet.getInt("report_month")),
+            resultSet.getLong("order_count"),
+            resultSet.getBigDecimal("sales_amount"),
+            resultSet.getBigDecimal("cost_amount")
+        ), filtered.parameters().toArray());
     }
 
     @Override
-    public List<Map<String, Object>> category(PageQuery query) {
+    public List<CategorySalesVO> category(PageQuery query) {
         QueryFilter filter = queryFilter(query);
         String sql = """
             SELECT i.category AS name, COALESCE(SUM(oi.amount), 0) AS sales_amount
@@ -83,14 +85,14 @@ public class SalesReportServiceImpl implements SalesReportService {
             GROUP BY i.category
             ORDER BY sales_amount DESC
             """.formatted(filter.whereClause());
-        return jdbc.query(sql, (resultSet, rowNum) -> Map.of(
-            "name", resultSet.getString("name"),
-            "value", resultSet.getBigDecimal("sales_amount")
+        return jdbc.query(sql, (resultSet, rowNum) -> new CategorySalesVO(
+            resultSet.getString("name"),
+            resultSet.getBigDecimal("sales_amount")
         ), filter.parameters().toArray());
     }
 
     @Override
-    public List<Map<String, Object>> customerTop(PageQuery query) {
+    public List<CustomerSalesRankVO> customerTop(PageQuery query) {
         QueryFilter filter = queryFilter(query);
         String sql = """
             SELECT c.customer_name AS name, COALESCE(SUM(oi.amount), 0) AS sales_amount
@@ -104,14 +106,14 @@ public class SalesReportServiceImpl implements SalesReportService {
             ORDER BY sales_amount DESC
             LIMIT 10
             """.formatted(filter.whereClause());
-        return jdbc.query(sql, (resultSet, rowNum) -> Map.of(
-            "name", resultSet.getString("name"),
-            "value", resultSet.getBigDecimal("sales_amount")
+        return jdbc.query(sql, (resultSet, rowNum) -> new CustomerSalesRankVO(
+            resultSet.getString("name"),
+            resultSet.getBigDecimal("sales_amount")
         ), filter.parameters().toArray());
     }
 
     @Override
-    public PageResult<Map<String, Object>> details(PageQuery query) {
+    public PageResult<SalesReportDetailVO> details(PageQuery query) {
         FilteredOrders filtered = filteredOrders(query);
         String sql = """
             SELECT YEAR(order_date) AS report_year,
@@ -123,18 +125,18 @@ public class SalesReportServiceImpl implements SalesReportService {
             GROUP BY YEAR(order_date), MONTH(order_date)
             ORDER BY report_year DESC, report_month DESC
             """.formatted(filtered.sql());
-        List<Map<String, Object>> all = jdbc.query(sql, (resultSet, rowNum) -> {
+        List<SalesReportDetailVO> all = jdbc.query(sql, (resultSet, rowNum) -> {
             BigDecimal sales = resultSet.getBigDecimal("sales_amount");
             BigDecimal cost = resultSet.getBigDecimal("cost_amount");
             BigDecimal profit = sales.subtract(cost);
-            Map<String, Object> row = new LinkedHashMap<>();
-            row.put("month", month(resultSet.getInt("report_year"), resultSet.getInt("report_month")));
-            row.put("orderCount", resultSet.getInt("order_count"));
-            row.put("salesAmount", sales);
-            row.put("costAmount", cost);
-            row.put("grossProfit", profit);
-            row.put("grossMargin", percentage(profit, sales));
-            return row;
+            return new SalesReportDetailVO(
+                month(resultSet.getInt("report_year"), resultSet.getInt("report_month")),
+                resultSet.getLong("order_count"),
+                sales,
+                cost,
+                profit,
+                percentage(profit, sales)
+            );
         }, filtered.parameters().toArray());
         int from = (int) Math.min(all.size(), (query.getPage() - 1) * query.getPageSize());
         int to = (int) Math.min(all.size(), from + query.getPageSize());
@@ -183,7 +185,10 @@ public class SalesReportServiceImpl implements SalesReportService {
             predicates.add("u.real_name LIKE ?");
             parameters.add("%" + query.getSalesperson().trim() + "%");
         }
-        return new QueryFilter(predicates.isEmpty() ? "" : "WHERE " + String.join(" AND ", predicates), parameters);
+        return new QueryFilter(
+            predicates.isEmpty() ? "" : "WHERE " + String.join(" AND ", predicates),
+            parameters
+        );
     }
 
     private BigDecimal percentage(BigDecimal value, BigDecimal total) {
```

## Modified file: erp-server\src\main\java\com\example\erp\export\ExcelExportService.java

```diff
warning: in the working copy of 'E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\pre-task-2\ExcelExportService.java', LF will be replaced by CRLF the next time Git touches it
warning: in the working copy of 'erp-server\src\main\java\com\example\erp\export\ExcelExportService.java', LF will be replaced by CRLF the next time Git touches it
diff --git "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-2\\ExcelExportService.java" "b/erp-server\\src\\main\\java\\com\\example\\erp\\export\\ExcelExportService.java"
index 7a26fed..00f1463 100644
--- "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-2\\ExcelExportService.java"
+++ "b/erp-server\\src\\main\\java\\com\\example\\erp\\export\\ExcelExportService.java"
@@ -75,9 +75,14 @@ public class ExcelExportService {
         List<Map<String, Object>> result = new java.util.ArrayList<>();
         long total;
         do {
-            PageResult<Map<String, Object>> page = salesReportService.details(query);
+            PageResult<SalesReportDetailVO> page = salesReportService.details(query);
             total = page.total();
-            result.addAll(page.records());
+            for (SalesReportDetailVO record : page.records()) {
+                result.add(objectMapper.convertValue(
+                    record,
+                    new TypeReference<java.util.LinkedHashMap<String, Object>>() {}
+                ));
+            }
             query.setPage(query.getPage() + 1);
         } while (result.size() < total);
         return result;
@@ -108,4 +113,3 @@ public class ExcelExportService {
 
     private record ExportSpec(String sheetName,String[] headers,String[] columns) {}
 }
-
```

## New file: erp-server\src\main\java\com\example\erp\dashboard\vo\DashboardSummaryVO.java

```diff
warning: in the working copy of 'erp-server\src\main\java\com\example\erp\dashboard\vo\DashboardSummaryVO.java', LF will be replaced by CRLF the next time Git touches it
diff --git "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\empty-file" "b/erp-server\\src\\main\\java\\com\\example\\erp\\dashboard\\vo\\DashboardSummaryVO.java"
index e69de29..4ea9e8b 100644
--- "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\empty-file"
+++ "b/erp-server\\src\\main\\java\\com\\example\\erp\\dashboard\\vo\\DashboardSummaryVO.java"
@@ -0,0 +1,24 @@
+package com.example.erp.dashboard.vo;
+
+import java.math.BigDecimal;
+
+public record DashboardSummaryVO(
+    BigDecimal salesOrderAmount,
+    BigDecimal purchaseOrderAmount,
+    BigDecimal inventoryValue,
+    BigDecimal receivableAmount,
+    BigDecimal payableAmount,
+    long productionOrderCount,
+    BigDecimal salesMoM,
+    boolean salesMoMAvailable,
+    BigDecimal purchaseMoM,
+    boolean purchaseMoMAvailable,
+    BigDecimal inventoryMoM,
+    boolean inventoryMoMAvailable,
+    BigDecimal receivableMoM,
+    boolean receivableMoMAvailable,
+    BigDecimal payableMoM,
+    boolean payableMoMAvailable,
+    BigDecimal productionMoM,
+    boolean productionMoMAvailable
+) {}
```

## New file: erp-server\src\main\java\com\example\erp\dashboard\vo\DashboardTrendPointVO.java

```diff
warning: in the working copy of 'erp-server\src\main\java\com\example\erp\dashboard\vo\DashboardTrendPointVO.java', LF will be replaced by CRLF the next time Git touches it
diff --git "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\empty-file" "b/erp-server\\src\\main\\java\\com\\example\\erp\\dashboard\\vo\\DashboardTrendPointVO.java"
index e69de29..d9cdd49 100644
--- "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\empty-file"
+++ "b/erp-server\\src\\main\\java\\com\\example\\erp\\dashboard\\vo\\DashboardTrendPointVO.java"
@@ -0,0 +1,5 @@
+package com.example.erp.dashboard.vo;
+
+import java.math.BigDecimal;
+
+public record DashboardTrendPointVO(String month, BigDecimal value) {}
```

## New file: erp-server\src\main\java\com\example\erp\dashboard\vo\ProductSalesRatioVO.java

```diff
warning: in the working copy of 'erp-server\src\main\java\com\example\erp\dashboard\vo\ProductSalesRatioVO.java', LF will be replaced by CRLF the next time Git touches it
diff --git "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\empty-file" "b/erp-server\\src\\main\\java\\com\\example\\erp\\dashboard\\vo\\ProductSalesRatioVO.java"
index e69de29..c4dce17 100644
--- "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\empty-file"
+++ "b/erp-server\\src\\main\\java\\com\\example\\erp\\dashboard\\vo\\ProductSalesRatioVO.java"
@@ -0,0 +1,5 @@
+package com.example.erp.dashboard.vo;
+
+import java.math.BigDecimal;
+
+public record ProductSalesRatioVO(String name, BigDecimal value) {}
```

## New file: erp-server\src\main\java\com\example\erp\dashboard\vo\DashboardTodoVO.java

```diff
warning: in the working copy of 'erp-server\src\main\java\com\example\erp\dashboard\vo\DashboardTodoVO.java', LF will be replaced by CRLF the next time Git touches it
diff --git "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\empty-file" "b/erp-server\\src\\main\\java\\com\\example\\erp\\dashboard\\vo\\DashboardTodoVO.java"
index e69de29..115eca0 100644
--- "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\empty-file"
+++ "b/erp-server\\src\\main\\java\\com\\example\\erp\\dashboard\\vo\\DashboardTodoVO.java"
@@ -0,0 +1,3 @@
+package com.example.erp.dashboard.vo;
+
+public record DashboardTodoVO(String label, long count, String color) {}
```

## New file: erp-server\src\main\java\com\example\erp\dashboard\vo\RecentDocumentVO.java

```diff
warning: in the working copy of 'erp-server\src\main\java\com\example\erp\dashboard\vo\RecentDocumentVO.java', LF will be replaced by CRLF the next time Git touches it
diff --git "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\empty-file" "b/erp-server\\src\\main\\java\\com\\example\\erp\\dashboard\\vo\\RecentDocumentVO.java"
index e69de29..98db37d 100644
--- "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\empty-file"
+++ "b/erp-server\\src\\main\\java\\com\\example\\erp\\dashboard\\vo\\RecentDocumentVO.java"
@@ -0,0 +1,14 @@
+package com.example.erp.dashboard.vo;
+
+import java.math.BigDecimal;
+import java.time.LocalDate;
+
+public record RecentDocumentVO(
+    Long id,
+    String orderNo,
+    String customerName,
+    BigDecimal totalAmount,
+    LocalDate orderDate,
+    LocalDate deliveryDate,
+    String status
+) {}
```

## New file: erp-server\src\main\java\com\example\erp\dashboard\vo\InventoryAlertVO.java

```diff
warning: in the working copy of 'erp-server\src\main\java\com\example\erp\dashboard\vo\InventoryAlertVO.java', LF will be replaced by CRLF the next time Git touches it
diff --git "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\empty-file" "b/erp-server\\src\\main\\java\\com\\example\\erp\\dashboard\\vo\\InventoryAlertVO.java"
index e69de29..b735c22 100644
--- "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\empty-file"
+++ "b/erp-server\\src\\main\\java\\com\\example\\erp\\dashboard\\vo\\InventoryAlertVO.java"
@@ -0,0 +1,9 @@
+package com.example.erp.dashboard.vo;
+
+public record InventoryAlertVO(
+    Long id,
+    String sku,
+    String productName,
+    int availableQuantity,
+    String status
+) {}
```

## New file: erp-server\src\main\java\com\example\erp\reports\vo\SalesReportSummaryVO.java

```diff
warning: in the working copy of 'erp-server\src\main\java\com\example\erp\reports\vo\SalesReportSummaryVO.java', LF will be replaced by CRLF the next time Git touches it
diff --git "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\empty-file" "b/erp-server\\src\\main\\java\\com\\example\\erp\\reports\\vo\\SalesReportSummaryVO.java"
index e69de29..b917071 100644
--- "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\empty-file"
+++ "b/erp-server\\src\\main\\java\\com\\example\\erp\\reports\\vo\\SalesReportSummaryVO.java"
@@ -0,0 +1,12 @@
+package com.example.erp.reports.vo;
+
+import java.math.BigDecimal;
+
+public record SalesReportSummaryVO(
+    BigDecimal salesAmount,
+    BigDecimal costAmount,
+    BigDecimal grossProfit,
+    BigDecimal grossMargin,
+    long orderCount,
+    BigDecimal averageOrderValue
+) {}
```

## New file: erp-server\src\main\java\com\example\erp\reports\vo\SalesTrendPointVO.java

```diff
warning: in the working copy of 'erp-server\src\main\java\com\example\erp\reports\vo\SalesTrendPointVO.java', LF will be replaced by CRLF the next time Git touches it
diff --git "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\empty-file" "b/erp-server\\src\\main\\java\\com\\example\\erp\\reports\\vo\\SalesTrendPointVO.java"
index e69de29..4ffbfd8 100644
--- "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\empty-file"
+++ "b/erp-server\\src\\main\\java\\com\\example\\erp\\reports\\vo\\SalesTrendPointVO.java"
@@ -0,0 +1,10 @@
+package com.example.erp.reports.vo;
+
+import java.math.BigDecimal;
+
+public record SalesTrendPointVO(
+    String month,
+    long orderCount,
+    BigDecimal salesAmount,
+    BigDecimal costAmount
+) {}
```

## New file: erp-server\src\main\java\com\example\erp\reports\vo\CategorySalesVO.java

```diff
warning: in the working copy of 'erp-server\src\main\java\com\example\erp\reports\vo\CategorySalesVO.java', LF will be replaced by CRLF the next time Git touches it
diff --git "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\empty-file" "b/erp-server\\src\\main\\java\\com\\example\\erp\\reports\\vo\\CategorySalesVO.java"
index e69de29..b657d68 100644
--- "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\empty-file"
+++ "b/erp-server\\src\\main\\java\\com\\example\\erp\\reports\\vo\\CategorySalesVO.java"
@@ -0,0 +1,5 @@
+package com.example.erp.reports.vo;
+
+import java.math.BigDecimal;
+
+public record CategorySalesVO(String name, BigDecimal value) {}
```

## New file: erp-server\src\main\java\com\example\erp\reports\vo\CustomerSalesRankVO.java

```diff
warning: in the working copy of 'erp-server\src\main\java\com\example\erp\reports\vo\CustomerSalesRankVO.java', LF will be replaced by CRLF the next time Git touches it
diff --git "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\empty-file" "b/erp-server\\src\\main\\java\\com\\example\\erp\\reports\\vo\\CustomerSalesRankVO.java"
index e69de29..f5469c2 100644
--- "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\empty-file"
+++ "b/erp-server\\src\\main\\java\\com\\example\\erp\\reports\\vo\\CustomerSalesRankVO.java"
@@ -0,0 +1,5 @@
+package com.example.erp.reports.vo;
+
+import java.math.BigDecimal;
+
+public record CustomerSalesRankVO(String name, BigDecimal value) {}
```

## New file: erp-server\src\main\java\com\example\erp\reports\vo\SalesReportDetailVO.java

```diff
warning: in the working copy of 'erp-server\src\main\java\com\example\erp\reports\vo\SalesReportDetailVO.java', LF will be replaced by CRLF the next time Git touches it
diff --git "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\empty-file" "b/erp-server\\src\\main\\java\\com\\example\\erp\\reports\\vo\\SalesReportDetailVO.java"
index e69de29..5a21906 100644
--- "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\empty-file"
+++ "b/erp-server\\src\\main\\java\\com\\example\\erp\\reports\\vo\\SalesReportDetailVO.java"
@@ -0,0 +1,12 @@
+package com.example.erp.reports.vo;
+
+import java.math.BigDecimal;
+
+public record SalesReportDetailVO(
+    String month,
+    long orderCount,
+    BigDecimal salesAmount,
+    BigDecimal costAmount,
+    BigDecimal grossProfit,
+    BigDecimal grossMargin
+) {}
```

## New file: erp-server\src\test\java\com\example\erp\contract\DashboardReportContractIntegrationTest.java

```diff
warning: in the working copy of 'erp-server\src\test\java\com\example\erp\contract\DashboardReportContractIntegrationTest.java', LF will be replaced by CRLF the next time Git touches it
diff --git "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\empty-file" "b/erp-server\\src\\test\\java\\com\\example\\erp\\contract\\DashboardReportContractIntegrationTest.java"
index e69de29..9df0803 100644
--- "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\empty-file"
+++ "b/erp-server\\src\\test\\java\\com\\example\\erp\\contract\\DashboardReportContractIntegrationTest.java"
@@ -0,0 +1,154 @@
+package com.example.erp.contract;
+
+import com.example.erp.dashboard.controller.DashboardController;
+import com.example.erp.dashboard.service.DashboardService;
+import com.example.erp.reports.controller.SalesReportController;
+import com.example.erp.reports.service.SalesReportService;
+import com.fasterxml.jackson.databind.JsonNode;
+import com.fasterxml.jackson.databind.ObjectMapper;
+import org.junit.jupiter.api.Test;
+import org.springframework.beans.factory.annotation.Autowired;
+import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
+import org.springframework.boot.test.context.SpringBootTest;
+import org.springframework.http.MediaType;
+import org.springframework.test.context.jdbc.Sql;
+import org.springframework.test.web.servlet.MockMvc;
+
+import java.lang.reflect.Method;
+import java.util.Arrays;
+import java.util.List;
+import java.util.Map;
+import java.util.stream.Stream;
+
+import static org.assertj.core.api.Assertions.assertThat;
+import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
+import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
+import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
+import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
+
+@SpringBootTest
+@AutoConfigureMockMvc
+@Sql(scripts = {"classpath:schema-test.sql", "classpath:data-test.sql"}, executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
+class DashboardReportContractIntegrationTest {
+
+    @Autowired MockMvc mvc;
+    @Autowired ObjectMapper objectMapper;
+
+    @Test
+    void dashboardAndReportPublicSignaturesDoNotExposeRawMaps() {
+        List<Class<?>> responseBoundaries = List.of(
+            DashboardController.class,
+            DashboardService.class,
+            SalesReportController.class,
+            SalesReportService.class
+        );
+
+        Stream<Method> publicMethods = responseBoundaries.stream()
+            .flatMap(type -> Arrays.stream(type.getDeclaredMethods()))
+            .filter(method -> java.lang.reflect.Modifier.isPublic(method.getModifiers()));
+
+        assertThat(publicMethods)
+            .allSatisfy(method -> assertThat(method.getGenericReturnType().getTypeName())
+                .as("%s#%s return type", method.getDeclaringClass().getSimpleName(), method.getName())
+                .doesNotContain("Map"));
+    }
+
+    @Test
+    void dashboardEndpointsExposeStableNamedFieldsAndJsonTypes() throws Exception {
+        String authorization = "Bearer " + token();
+
+        mvc.perform(get("/api/dashboard/summary").header("Authorization", authorization))
+            .andExpect(status().isOk())
+            .andExpect(jsonPath("$.data.salesOrderAmount").isNumber())
+            .andExpect(jsonPath("$.data.productionOrderCount").isNumber())
+            .andExpect(jsonPath("$.data.salesMoMAvailable").isBoolean())
+            .andExpect(jsonPath("$.data.productionMoMAvailable").isBoolean())
+            .andExpect(jsonPath("$.data.metadata").doesNotExist());
+
+        mvc.perform(get("/api/dashboard/sales-trend").param("range", "2m").header("Authorization", authorization))
+            .andExpect(status().isOk())
+            .andExpect(jsonPath("$.data").isArray())
+            .andExpect(jsonPath("$.data[0].month").isString())
+            .andExpect(jsonPath("$.data[0].value").isNumber());
+
+        mvc.perform(get("/api/dashboard/product-sales-ratio").header("Authorization", authorization))
+            .andExpect(status().isOk())
+            .andExpect(jsonPath("$.data[0].name").isString())
+            .andExpect(jsonPath("$.data[0].value").isNumber());
+
+        mvc.perform(get("/api/dashboard/todo-list").header("Authorization", authorization))
+            .andExpect(status().isOk())
+            .andExpect(jsonPath("$.data[0].label").isString())
+            .andExpect(jsonPath("$.data[0].count").isNumber())
+            .andExpect(jsonPath("$.data[0].color").isString());
+
+        mvc.perform(get("/api/dashboard/recent-documents").header("Authorization", authorization))
+            .andExpect(status().isOk())
+            .andExpect(jsonPath("$.data[0].id").isNumber())
+            .andExpect(jsonPath("$.data[0].orderNo").isString())
+            .andExpect(jsonPath("$.data[0].totalAmount").isNumber())
+            .andExpect(jsonPath("$.data[0].orderDate").isString())
+            .andExpect(jsonPath("$.data[0].metadata").doesNotExist());
+
+        mvc.perform(get("/api/dashboard/inventory-alerts").header("Authorization", authorization))
+            .andExpect(status().isOk())
+            .andExpect(jsonPath("$.data[0].id").isNumber())
+            .andExpect(jsonPath("$.data[0].sku").isString())
+            .andExpect(jsonPath("$.data[0].availableQuantity").isNumber())
+            .andExpect(jsonPath("$.data[0].status").isString());
+    }
+
+    @Test
+    void salesReportEndpointsExposeStableNamedFieldsAndJsonTypes() throws Exception {
+        String authorization = "Bearer " + token();
+
+        mvc.perform(get("/api/reports/sales/summary").header("Authorization", authorization))
+            .andExpect(status().isOk())
+            .andExpect(jsonPath("$.data.salesAmount").isNumber())
+            .andExpect(jsonPath("$.data.costAmount").isNumber())
+            .andExpect(jsonPath("$.data.grossProfit").isNumber())
+            .andExpect(jsonPath("$.data.grossMargin").isNumber())
+            .andExpect(jsonPath("$.data.orderCount").isNumber())
+            .andExpect(jsonPath("$.data.averageOrderValue").isNumber())
+            .andExpect(jsonPath("$.data.metadata").doesNotExist());
+
+        mvc.perform(get("/api/reports/sales/trend").header("Authorization", authorization))
+            .andExpect(status().isOk())
+            .andExpect(jsonPath("$.data[0].month").isString())
+            .andExpect(jsonPath("$.data[0].orderCount").isNumber())
+            .andExpect(jsonPath("$.data[0].salesAmount").isNumber())
+            .andExpect(jsonPath("$.data[0].costAmount").isNumber());
+
+        mvc.perform(get("/api/reports/sales/category").header("Authorization", authorization))
+            .andExpect(status().isOk())
+            .andExpect(jsonPath("$.data[0].name").isString())
+            .andExpect(jsonPath("$.data[0].value").isNumber());
+
+        mvc.perform(get("/api/reports/sales/customer-top").header("Authorization", authorization))
+            .andExpect(status().isOk())
+            .andExpect(jsonPath("$.data[0].name").isString())
+            .andExpect(jsonPath("$.data[0].value").isNumber());
+
+        mvc.perform(get("/api/reports/sales/details").param("page", "1").param("pageSize", "10")
+                .header("Authorization", authorization))
+            .andExpect(status().isOk())
+            .andExpect(jsonPath("$.data.total").isNumber())
+            .andExpect(jsonPath("$.data.page").value(1))
+            .andExpect(jsonPath("$.data.pageSize").value(10))
+            .andExpect(jsonPath("$.data.records[0].month").isString())
+            .andExpect(jsonPath("$.data.records[0].salesAmount").isNumber())
+            .andExpect(jsonPath("$.data.records[0].grossMargin").isNumber())
+            .andExpect(jsonPath("$.data.records[0].metadata").doesNotExist());
+    }
+
+    private String token() throws Exception {
+        String payload = objectMapper.writeValueAsString(Map.of("username", "admin", "password", "123456"));
+        String response = mvc.perform(post("/api/auth/login")
+                .contentType(MediaType.APPLICATION_JSON)
+                .content(payload))
+            .andExpect(status().isOk())
+            .andReturn().getResponse().getContentAsString();
+        JsonNode json = objectMapper.readTree(response);
+        return json.path("data").path("token").asText();
+    }
+}
```

## New file: erp-web\src\types\dashboard.ts

```diff
warning: in the working copy of 'erp-web\src\types\dashboard.ts', LF will be replaced by CRLF the next time Git touches it
diff --git "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\empty-file" "b/erp-web\\src\\types\\dashboard.ts"
index e69de29..baf611d 100644
--- "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\empty-file"
+++ "b/erp-web\\src\\types\\dashboard.ts"
@@ -0,0 +1,54 @@
+export interface DashboardSummary {
+  salesOrderAmount: number
+  purchaseOrderAmount: number
+  inventoryValue: number
+  receivableAmount: number
+  payableAmount: number
+  productionOrderCount: number
+  salesMoM: number | null
+  salesMoMAvailable: boolean
+  purchaseMoM: number | null
+  purchaseMoMAvailable: boolean
+  inventoryMoM: number | null
+  inventoryMoMAvailable: boolean
+  receivableMoM: number | null
+  receivableMoMAvailable: boolean
+  payableMoM: number | null
+  payableMoMAvailable: boolean
+  productionMoM: number | null
+  productionMoMAvailable: boolean
+}
+
+export interface DashboardTrendPoint {
+  month: string
+  value: number
+}
+
+export interface ProductSalesRatio {
+  name: string
+  value: number
+}
+
+export interface DashboardTodo {
+  label: string
+  count: number
+  color: string
+}
+
+export interface RecentDocument {
+  id: number
+  orderNo: string
+  customerName: string
+  totalAmount: number
+  orderDate: string
+  deliveryDate: string
+  status: string
+}
+
+export interface InventoryAlert {
+  id: number
+  sku: string
+  productName: string
+  availableQuantity: number
+  status: string
+}
```

## New file: erp-web\src\types\reports.ts

```diff
warning: in the working copy of 'erp-web\src\types\reports.ts', LF will be replaced by CRLF the next time Git touches it
diff --git "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\empty-file" "b/erp-web\\src\\types\\reports.ts"
index e69de29..3d62c2b 100644
--- "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\empty-file"
+++ "b/erp-web\\src\\types\\reports.ts"
@@ -0,0 +1,38 @@
+import type { PageResult } from './common'
+
+export interface SalesReportSummary {
+  salesAmount: number
+  costAmount: number
+  grossProfit: number
+  grossMargin: number
+  orderCount: number
+  averageOrderValue: number
+}
+
+export interface SalesTrendPoint {
+  month: string
+  orderCount: number
+  salesAmount: number
+  costAmount: number
+}
+
+export interface CategorySales {
+  name: string
+  value: number
+}
+
+export interface CustomerSalesRank {
+  name: string
+  value: number
+}
+
+export interface SalesReportDetail {
+  month: string
+  orderCount: number
+  salesAmount: number
+  costAmount: number
+  grossProfit: number
+  grossMargin: number
+}
+
+export type SalesReportDetailPage = PageResult<SalesReportDetail>
```
