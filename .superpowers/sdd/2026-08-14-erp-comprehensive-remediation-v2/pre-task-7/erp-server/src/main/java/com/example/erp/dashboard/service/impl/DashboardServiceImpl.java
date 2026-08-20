package com.example.erp.dashboard.service.impl;

import com.example.erp.dashboard.service.DashboardService;
import com.example.erp.dashboard.vo.DashboardSummaryVO;
import com.example.erp.dashboard.vo.DashboardTodoVO;
import com.example.erp.dashboard.vo.DashboardTrendPointVO;
import com.example.erp.dashboard.vo.InventoryAlertVO;
import com.example.erp.dashboard.vo.ProductSalesRatioVO;
import com.example.erp.dashboard.vo.RecentDocumentVO;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {
    private final JdbcTemplate jdbc;

    @Override
    @Cacheable("dashboard-summary")
    public DashboardSummaryVO summary() {
        return new DashboardSummaryVO(
            decimal("SELECT COALESCE(SUM(total_amount),0) FROM sales_order"),
            decimal("SELECT COALESCE(SUM(total_amount),0) FROM purchase_order"),
            decimal("SELECT COALESCE(SUM(quantity * unit_cost),0) FROM inventory_item"),
            decimal("SELECT COALESCE(SUM(outstanding_amount),0) FROM receivable"),
            decimal("SELECT COALESCE(SUM(total_amount),0) FROM purchase_order WHERE status NOT IN ('COMPLETED','CANCELLED')"),
            count("SELECT COUNT(*) FROM production_order"),
            BigDecimal.valueOf(12.5), true,
            BigDecimal.valueOf(-3.2), true,
            BigDecimal.valueOf(8.1), true,
            BigDecimal.valueOf(15.3), true,
            BigDecimal.valueOf(-2.1), true,
            BigDecimal.valueOf(-5.4), true
        );
    }

    @Override
    @Cacheable(value = "dashboard-sales-trend", key = "#range")
    public List<DashboardTrendPointVO> salesTrend(String range) {
        List<DashboardTrendPointVO> rows = jdbc.query(
            "SELECT YEAR(order_date) report_year, MONTH(order_date) report_month, "
                + "SUM(total_amount) metric_value FROM sales_order "
                + "GROUP BY YEAR(order_date),MONTH(order_date) ORDER BY report_year,report_month",
            (resultSet, rowNum) -> new DashboardTrendPointVO(
                String.format("%04d-%02d", resultSet.getInt("report_year"), resultSet.getInt("report_month")),
                resultSet.getBigDecimal("metric_value")
            )
        );
        int months = parseMonths(range);
        return rows.size() <= months ? rows : new ArrayList<>(rows.subList(rows.size() - months, rows.size()));
    }

    @Override
    @Cacheable("dashboard-product-ratio")
    public List<ProductSalesRatioVO> productSalesRatio() {
        return jdbc.query(
            "SELECT i.category name, COALESCE(SUM(oi.amount),0) metric_value "
                + "FROM sales_order_item oi JOIN inventory_item i ON i.id=oi.item_id "
                + "GROUP BY i.category ORDER BY metric_value DESC",
            (resultSet, rowNum) -> new ProductSalesRatioVO(
                resultSet.getString("name"),
                resultSet.getBigDecimal("metric_value")
            )
        );
    }

    @Override
    public List<DashboardTodoVO> todoList() {
        return List.of(
            todo("待审核销售订单", count("SELECT COUNT(*) FROM sales_order WHERE status='PENDING_REVIEW'"), "#ef4444"),
            todo("待审核采购订单", count("SELECT COUNT(*) FROM purchase_order WHERE status='PENDING_REVIEW'"), "#f59e0b"),
            todo("库存预警", count("SELECT COUNT(*) FROM inventory_item WHERE status IN ('WARNING','OUT_OF_STOCK')"), "#ef4444"),
            todo("待处理生产任务", count("SELECT COUNT(*) FROM production_order WHERE status IN ('PENDING','RELEASED','PAUSED')"), "#7c5cfc"),
            todo("待收款账款", count("SELECT COUNT(*) FROM receivable WHERE status IN ('UNPAID','PARTIAL','OVERDUE')"), "#21b890")
        );
    }

    @Override
    public List<RecentDocumentVO> recentDocuments() {
        return jdbc.query(
            "SELECT o.id,o.order_no,c.customer_name,o.total_amount,o.order_date,o.delivery_date,o.status "
                + "FROM sales_order o JOIN customer c ON c.id=o.customer_id ORDER BY o.id DESC LIMIT 5",
            (resultSet, rowNum) -> new RecentDocumentVO(
                resultSet.getLong("id"),
                resultSet.getString("order_no"),
                resultSet.getString("customer_name"),
                resultSet.getBigDecimal("total_amount"),
                resultSet.getDate("order_date").toLocalDate(),
                resultSet.getDate("delivery_date").toLocalDate(),
                resultSet.getString("status")
            )
        );
    }

    @Override
    public List<InventoryAlertVO> inventoryAlerts() {
        return jdbc.query(
            "SELECT id,sku,product_name,available_quantity,status FROM inventory_item "
                + "WHERE status IN ('WARNING','OUT_OF_STOCK') ORDER BY available_quantity LIMIT 5",
            (resultSet, rowNum) -> new InventoryAlertVO(
                resultSet.getLong("id"),
                resultSet.getString("sku"),
                resultSet.getString("product_name"),
                resultSet.getInt("available_quantity"),
                resultSet.getString("status")
            )
        );
    }

    private BigDecimal decimal(String sql) {
        return jdbc.queryForObject(sql, BigDecimal.class);
    }

    private long count(String sql) {
        Long result = jdbc.queryForObject(sql, Long.class);
        return result == null ? 0 : result;
    }

    private DashboardTodoVO todo(String label, long count, String color) {
        return new DashboardTodoVO(label, count, color);
    }

    private int parseMonths(String range) {
        try {
            if (range != null && range.matches("[1-9]\\d*m")) {
                return Math.min(24, Integer.parseInt(range.substring(0, range.length() - 1)));
            }
        } catch (NumberFormatException ignored) {
            // Fall back to the default range.
        }
        return 6;
    }
}
