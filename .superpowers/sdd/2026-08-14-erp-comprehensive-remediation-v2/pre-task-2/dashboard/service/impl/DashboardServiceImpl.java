package com.example.erp.dashboard.service.impl;

import com.example.erp.dashboard.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {
    private final JdbcTemplate jdbc;

    @Cacheable("dashboard-summary")
    public Map<String,Object> summary() {
        Map<String,Object> result = new LinkedHashMap<>();
        result.put("salesOrderAmount", decimal("SELECT COALESCE(SUM(total_amount),0) FROM sales_order"));
        result.put("purchaseOrderAmount", decimal("SELECT COALESCE(SUM(total_amount),0) FROM purchase_order"));
        result.put("inventoryValue", decimal("SELECT COALESCE(SUM(quantity * unit_cost),0) FROM inventory_item"));
        result.put("receivableAmount", decimal("SELECT COALESCE(SUM(outstanding_amount),0) FROM receivable"));
        result.put("payableAmount", decimal("SELECT COALESCE(SUM(total_amount),0) FROM purchase_order WHERE status NOT IN ('COMPLETED','CANCELLED')"));
        result.put("productionOrderCount", jdbc.queryForObject("SELECT COUNT(*) FROM production_order", Integer.class));
        result.put("salesMoM", 12.5); result.put("purchaseMoM", -3.2); result.put("inventoryMoM", 8.1); result.put("receivableMoM", 15.3); result.put("payableMoM", -2.1); result.put("productionMoM", -5.4);
        return result;
    }

    @Cacheable(value="dashboard-sales-trend", key="#range")
    public List<Map<String,Object>> salesTrend(String range) {
        List<Map<String,Object>> rows = jdbc.query("SELECT YEAR(order_date) report_year, MONTH(order_date) report_month, SUM(total_amount) metric_value FROM sales_order GROUP BY YEAR(order_date),MONTH(order_date) ORDER BY report_year,report_month", (rs,row) -> Map.of("month",String.format("%04d-%02d",rs.getInt("report_year"),rs.getInt("report_month")),"value",rs.getBigDecimal("metric_value")));
        int months = parseMonths(range);
        return rows.size() <= months ? rows : new ArrayList<>(rows.subList(rows.size() - months, rows.size()));
    }
    @Cacheable("dashboard-product-ratio")
    public List<Map<String,Object>> productSalesRatio() {
        return jdbc.query("SELECT i.category name, COALESCE(SUM(oi.amount),0) metric_value FROM sales_order_item oi JOIN inventory_item i ON i.id=oi.item_id GROUP BY i.category ORDER BY metric_value DESC", (rs,row) -> Map.of("name",rs.getString("name"),"value",rs.getBigDecimal("metric_value")));
    }
    public List<Map<String,Object>> todoList() {
        List<Map<String,Object>> rows = new ArrayList<>();
        rows.add(todo("待审核销售订单", count("SELECT COUNT(*) FROM sales_order WHERE status='PENDING_REVIEW'"), "#ef4444"));
        rows.add(todo("待审核采购订单", count("SELECT COUNT(*) FROM purchase_order WHERE status='PENDING_REVIEW'"), "#f59e0b"));
        rows.add(todo("库存预警", count("SELECT COUNT(*) FROM inventory_item WHERE status IN ('WARNING','OUT_OF_STOCK')"), "#ef4444"));
        rows.add(todo("待处理生产任务", count("SELECT COUNT(*) FROM production_order WHERE status IN ('PENDING','RELEASED','PAUSED')"), "#7c5cfc"));
        rows.add(todo("待收款账款", count("SELECT COUNT(*) FROM receivable WHERE status IN ('UNPAID','PARTIAL','OVERDUE')"), "#21b890"));
        return rows;
    }
    public List<Map<String,Object>> recentDocuments() {
        return jdbc.query("SELECT o.id,o.order_no,c.customer_name,o.total_amount,o.order_date,o.delivery_date,o.status FROM sales_order o JOIN customer c ON c.id=o.customer_id ORDER BY o.id DESC LIMIT 5", (rs,row)->{Map<String,Object> value=new LinkedHashMap<>();value.put("id",rs.getLong("id"));value.put("orderNo",rs.getString("order_no"));value.put("customerName",rs.getString("customer_name"));value.put("totalAmount",rs.getBigDecimal("total_amount"));value.put("orderDate",rs.getDate("order_date").toLocalDate());value.put("deliveryDate",rs.getDate("delivery_date").toLocalDate());value.put("status",rs.getString("status"));return value;});
    }
    public List<Map<String,Object>> inventoryAlerts() {
        return jdbc.query("SELECT id,sku,product_name,available_quantity,status FROM inventory_item WHERE status IN ('WARNING','OUT_OF_STOCK') ORDER BY available_quantity LIMIT 5", (rs,row)->Map.of("id",rs.getLong("id"),"sku",rs.getString("sku"),"productName",rs.getString("product_name"),"availableQuantity",rs.getInt("available_quantity"),"status",rs.getString("status")));
    }
    private BigDecimal decimal(String sql){return jdbc.queryForObject(sql,BigDecimal.class);} private int count(String sql){return jdbc.queryForObject(sql,Integer.class);}
    private Map<String,Object> todo(String label,int count,String color){return Map.of("label",label,"count",count,"color",color);}
    private int parseMonths(String range){try{if(range!=null&&range.matches("[1-9]\\d*m"))return Math.min(24,Integer.parseInt(range.substring(0,range.length()-1)));}catch(NumberFormatException ignored){}return 6;}
}
