package com.example.erp.reports.service.impl;

import com.example.erp.common.PageQuery;
import com.example.erp.common.PageResult;
import com.example.erp.reports.service.SalesReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class SalesReportServiceImpl implements SalesReportService {
    private final JdbcTemplate jdbc;

    @Override
    public Map<String, Object> summary(PageQuery query) {
        FilteredOrders filtered = filteredOrders(query);
        String sql = """
            SELECT COALESCE(SUM(sales_amount), 0),
                   COALESCE(SUM(cost_amount), 0),
                   COUNT(*)
            FROM (%s) report_orders
            """.formatted(filtered.sql());
        return jdbc.queryForObject(sql, (resultSet, rowNum) -> {
            BigDecimal sales = resultSet.getBigDecimal(1);
            BigDecimal cost = resultSet.getBigDecimal(2);
            int orderCount = resultSet.getInt(3);
            BigDecimal profit = sales.subtract(cost);
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("salesAmount", sales);
            result.put("costAmount", cost);
            result.put("grossProfit", profit);
            result.put("orderCount", orderCount);
            result.put("averageOrderValue", orderCount == 0
                ? BigDecimal.ZERO
                : sales.divide(BigDecimal.valueOf(orderCount), 2, RoundingMode.HALF_UP));
            result.put("grossMargin", percentage(profit, sales));
            return result;
        }, filtered.parameters().toArray());
    }

    @Override
    public List<Map<String, Object>> trend(PageQuery query) {
        FilteredOrders filtered = filteredOrders(query);
        String sql = """
            SELECT YEAR(order_date) AS report_year,
                   MONTH(order_date) AS report_month,
                   COUNT(*) AS order_count,
                   COALESCE(SUM(sales_amount), 0) AS sales_amount,
                   COALESCE(SUM(cost_amount), 0) AS cost_amount
            FROM (%s) report_orders
            GROUP BY YEAR(order_date), MONTH(order_date)
            ORDER BY report_year, report_month
            """.formatted(filtered.sql());
        return jdbc.query(sql, (resultSet, rowNum) -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("month", month(resultSet.getInt("report_year"), resultSet.getInt("report_month")));
            row.put("orderCount", resultSet.getInt("order_count"));
            row.put("salesAmount", resultSet.getBigDecimal("sales_amount"));
            row.put("costAmount", resultSet.getBigDecimal("cost_amount"));
            return row;
        }, filtered.parameters().toArray());
    }

    @Override
    public List<Map<String, Object>> category(PageQuery query) {
        QueryFilter filter = queryFilter(query);
        String sql = """
            SELECT i.category AS name, COALESCE(SUM(oi.amount), 0) AS sales_amount
            FROM sales_order o
            JOIN customer c ON c.id = o.customer_id
            LEFT JOIN sys_user u ON u.id = o.created_by
            JOIN sales_order_item oi ON oi.order_id = o.id
            JOIN inventory_item i ON i.id = oi.item_id
            %s
            GROUP BY i.category
            ORDER BY sales_amount DESC
            """.formatted(filter.whereClause());
        return jdbc.query(sql, (resultSet, rowNum) -> Map.of(
            "name", resultSet.getString("name"),
            "value", resultSet.getBigDecimal("sales_amount")
        ), filter.parameters().toArray());
    }

    @Override
    public List<Map<String, Object>> customerTop(PageQuery query) {
        QueryFilter filter = queryFilter(query);
        String sql = """
            SELECT c.customer_name AS name, COALESCE(SUM(oi.amount), 0) AS sales_amount
            FROM sales_order o
            JOIN customer c ON c.id = o.customer_id
            LEFT JOIN sys_user u ON u.id = o.created_by
            JOIN sales_order_item oi ON oi.order_id = o.id
            JOIN inventory_item i ON i.id = oi.item_id
            %s
            GROUP BY c.id, c.customer_name
            ORDER BY sales_amount DESC
            LIMIT 10
            """.formatted(filter.whereClause());
        return jdbc.query(sql, (resultSet, rowNum) -> Map.of(
            "name", resultSet.getString("name"),
            "value", resultSet.getBigDecimal("sales_amount")
        ), filter.parameters().toArray());
    }

    @Override
    public PageResult<Map<String, Object>> details(PageQuery query) {
        FilteredOrders filtered = filteredOrders(query);
        String sql = """
            SELECT YEAR(order_date) AS report_year,
                   MONTH(order_date) AS report_month,
                   COUNT(*) AS order_count,
                   COALESCE(SUM(sales_amount), 0) AS sales_amount,
                   COALESCE(SUM(cost_amount), 0) AS cost_amount
            FROM (%s) report_orders
            GROUP BY YEAR(order_date), MONTH(order_date)
            ORDER BY report_year DESC, report_month DESC
            """.formatted(filtered.sql());
        List<Map<String, Object>> all = jdbc.query(sql, (resultSet, rowNum) -> {
            BigDecimal sales = resultSet.getBigDecimal("sales_amount");
            BigDecimal cost = resultSet.getBigDecimal("cost_amount");
            BigDecimal profit = sales.subtract(cost);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("month", month(resultSet.getInt("report_year"), resultSet.getInt("report_month")));
            row.put("orderCount", resultSet.getInt("order_count"));
            row.put("salesAmount", sales);
            row.put("costAmount", cost);
            row.put("grossProfit", profit);
            row.put("grossMargin", percentage(profit, sales));
            return row;
        }, filtered.parameters().toArray());
        int from = (int) Math.min(all.size(), (query.getPage() - 1) * query.getPageSize());
        int to = (int) Math.min(all.size(), from + query.getPageSize());
        return PageResult.of(all.size(), all.subList(from, to), query.getPage(), query.getPageSize());
    }

    private FilteredOrders filteredOrders(PageQuery query) {
        QueryFilter filter = queryFilter(query);
        boolean categoryFiltered = hasText(query.getCategory());
        String salesAmount = categoryFiltered ? "COALESCE(SUM(oi.amount), 0)" : "o.total_amount";
        String sql = """
            SELECT o.id, o.order_date, %s AS sales_amount,
                   COALESCE(SUM(oi.quantity * i.unit_cost), 0) AS cost_amount
            FROM sales_order o
            JOIN customer c ON c.id = o.customer_id
            LEFT JOIN sys_user u ON u.id = o.created_by
            LEFT JOIN sales_order_item oi ON oi.order_id = o.id
            LEFT JOIN inventory_item i ON i.id = oi.item_id
            %s
            GROUP BY o.id, o.order_date, o.total_amount
            """.formatted(salesAmount, filter.whereClause());
        return new FilteredOrders(sql, filter.parameters());
    }

    private QueryFilter queryFilter(PageQuery query) {
        List<String> predicates = new ArrayList<>();
        List<Object> parameters = new ArrayList<>();
        if (query.getStartDate() != null) {
            predicates.add("o.order_date >= ?");
            parameters.add(query.getStartDate());
        }
        if (query.getEndDate() != null) {
            predicates.add("o.order_date <= ?");
            parameters.add(query.getEndDate());
        }
        String customer = hasText(query.getCustomer()) ? query.getCustomer() : query.getCustomerName();
        if (hasText(customer)) {
            predicates.add("c.customer_name LIKE ?");
            parameters.add("%" + customer.trim() + "%");
        }
        if (hasText(query.getCategory())) {
            predicates.add("i.category = ?");
            parameters.add(query.getCategory().trim());
        }
        if (hasText(query.getSalesperson())) {
            predicates.add("u.real_name LIKE ?");
            parameters.add("%" + query.getSalesperson().trim() + "%");
        }
        return new QueryFilter(predicates.isEmpty() ? "" : "WHERE " + String.join(" AND ", predicates), parameters);
    }

    private BigDecimal percentage(BigDecimal value, BigDecimal total) {
        return total.signum() == 0
            ? BigDecimal.ZERO
            : value.multiply(BigDecimal.valueOf(100)).divide(total, 2, RoundingMode.HALF_UP);
    }

    private String month(int year, int month) {
        return String.format("%04d-%02d", year, month);
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private record QueryFilter(String whereClause, List<Object> parameters) {}
    private record FilteredOrders(String sql, List<Object> parameters) {}
}
