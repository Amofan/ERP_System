package com.example.erp.dashboard.service.impl;

import com.example.erp.dashboard.service.DashboardService;
import com.example.erp.dashboard.vo.DashboardSummaryVO;
import com.example.erp.dashboard.vo.DashboardRange;
import com.example.erp.dashboard.vo.DashboardTodoVO;
import com.example.erp.dashboard.vo.DashboardTrendPointVO;
import com.example.erp.dashboard.vo.InventoryAlertVO;
import com.example.erp.dashboard.vo.ProductSalesRatioVO;
import com.example.erp.dashboard.vo.RecentDocumentVO;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {
    private static final ZoneId DASHBOARD_ZONE = ZoneId.of("Asia/Shanghai");
    private final JdbcTemplate jdbc;
    private final Clock clock;

    @Override
    @Cacheable("dashboard-summary")
    public DashboardSummaryVO summary() {
        LocalDate currentMonthStart = currentMonth().atDay(1);
        LocalDate currentMonthEnd = currentMonthStart.plusMonths(1);
        LocalDate previousMonthStart = currentMonthStart.minusMonths(1);

        BigDecimal salesCurrent = decimalBetween("SELECT COALESCE(SUM(total_amount),0) FROM sales_order WHERE order_date >= ? AND order_date < ?", currentMonthStart, currentMonthEnd);
        BigDecimal salesPrevious = decimalBetween("SELECT COALESCE(SUM(total_amount),0) FROM sales_order WHERE order_date >= ? AND order_date < ?", previousMonthStart, currentMonthStart);
        BigDecimal purchaseCurrent = decimalBetween("SELECT COALESCE(SUM(total_amount),0) FROM purchase_order WHERE order_date >= ? AND order_date < ?", currentMonthStart, currentMonthEnd);
        BigDecimal purchasePrevious = decimalBetween("SELECT COALESCE(SUM(total_amount),0) FROM purchase_order WHERE order_date >= ? AND order_date < ?", previousMonthStart, currentMonthStart);
        long productionCurrent = countBetween("SELECT COUNT(*) FROM production_order WHERE created_at >= ? AND created_at < ?", currentMonthStart, currentMonthEnd);
        long productionPrevious = countBetween("SELECT COUNT(*) FROM production_order WHERE created_at >= ? AND created_at < ?", previousMonthStart, currentMonthStart);

        return new DashboardSummaryVO(
            decimal("SELECT COALESCE(SUM(total_amount),0) FROM sales_order"),
            decimal("SELECT COALESCE(SUM(total_amount),0) FROM purchase_order"),
            decimal("SELECT COALESCE(SUM(quantity * unit_cost),0) FROM inventory_item"),
            decimal("SELECT COALESCE(SUM(outstanding_amount),0) FROM receivable"),
            decimal("SELECT COALESCE(SUM(total_amount),0) FROM purchase_order WHERE status NOT IN ('COMPLETED','CANCELLED')"),
            count("SELECT COUNT(*) FROM production_order"),
            percentageChange(salesCurrent, salesPrevious), true,
            percentageChange(purchaseCurrent, purchasePrevious), true,
            null, false,
            null, false,
            null, false,
            percentageChange(BigDecimal.valueOf(productionCurrent), BigDecimal.valueOf(productionPrevious)), true
        );
    }

    @Override
    @Cacheable(value = "dashboard-sales-trend", key = "#range.value")
    public List<DashboardTrendPointVO> salesTrend(DashboardRange range) {
        YearMonth endMonth = currentMonth();
        YearMonth startMonth = endMonth.minusMonths(range.getMonths() - 1L);
        LocalDate startInclusive = startMonth.atDay(1);
        LocalDate endExclusive = endMonth.plusMonths(1).atDay(1);
        Map<YearMonth, BigDecimal> values = new LinkedHashMap<>();
        jdbc.query(
            "SELECT YEAR(order_date) report_year, MONTH(order_date) report_month, SUM(total_amount) metric_value "
                + "FROM sales_order WHERE order_date >= ? AND order_date < ? "
                + "GROUP BY YEAR(order_date), MONTH(order_date)",
            (RowCallbackHandler) resultSet -> values.put(
                YearMonth.of(resultSet.getInt("report_year"), resultSet.getInt("report_month")),
                resultSet.getBigDecimal("metric_value")
            ),
            startInclusive,
            endExclusive
        );
        return java.util.stream.IntStream.range(0, range.getMonths())
            .mapToObj(startMonth::plusMonths)
            .map(month -> new DashboardTrendPointVO(month.toString(), values.getOrDefault(month, BigDecimal.ZERO)))
            .toList();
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

    private BigDecimal decimalBetween(String sql, LocalDate startInclusive, LocalDate endExclusive) {
        return jdbc.queryForObject(sql, BigDecimal.class, startInclusive, endExclusive);
    }

    private long count(String sql) {
        Long result = jdbc.queryForObject(sql, Long.class);
        return result == null ? 0 : result;
    }

    private long countBetween(String sql, LocalDate startInclusive, LocalDate endExclusive) {
        Long result = jdbc.queryForObject(sql, Long.class,
            Timestamp.valueOf(startInclusive.atStartOfDay()), Timestamp.valueOf(endExclusive.atStartOfDay()));
        return result == null ? 0 : result;
    }

    private DashboardTodoVO todo(String label, long count, String color) {
        return new DashboardTodoVO(label, count, color);
    }

    private YearMonth currentMonth() {
        return YearMonth.now(clock.withZone(DASHBOARD_ZONE));
    }

    private BigDecimal percentageChange(BigDecimal current, BigDecimal previous) {
        if (previous.signum() == 0) {
            return current.signum() == 0 ? BigDecimal.ZERO.setScale(1) : BigDecimal.valueOf(100).setScale(1);
        }
        return current.subtract(previous).multiply(BigDecimal.valueOf(100)).divide(previous, 1, RoundingMode.HALF_UP);
    }
}
