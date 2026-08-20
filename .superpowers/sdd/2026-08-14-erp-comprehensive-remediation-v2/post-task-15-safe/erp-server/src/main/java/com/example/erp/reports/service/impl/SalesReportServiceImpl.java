package com.example.erp.reports.service.impl;

import com.example.erp.common.PageQuery;
import com.example.erp.common.PageResult;
import com.example.erp.reports.service.SalesReportService;
import com.example.erp.reports.vo.CategorySalesVO;
import com.example.erp.reports.vo.CustomerSalesRankVO;
import com.example.erp.reports.vo.SalesReportDetailVO;
import com.example.erp.reports.vo.SalesReportSummaryVO;
import com.example.erp.reports.vo.SalesTrendPointVO;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SalesReportServiceImpl implements SalesReportService {
    private final JdbcTemplate jdbc;

    @Override
    public SalesReportSummaryVO summary(PageQuery query) {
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
            long orderCount = resultSet.getLong(3);
            BigDecimal profit = sales.subtract(cost);
            BigDecimal averageOrderValue = orderCount == 0
                ? BigDecimal.ZERO
                : sales.divide(BigDecimal.valueOf(orderCount), 2, RoundingMode.HALF_UP);
            return new SalesReportSummaryVO(
                sales,
                cost,
                profit,
                percentage(profit, sales),
                orderCount,
                averageOrderValue
            );
        }, filtered.parameters().toArray());
    }

    @Override
    public List<SalesTrendPointVO> trend(PageQuery query) {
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
        return jdbc.query(sql, (resultSet, rowNum) -> new SalesTrendPointVO(
            month(resultSet.getInt("report_year"), resultSet.getInt("report_month")),
            resultSet.getLong("order_count"),
            resultSet.getBigDecimal("sales_amount"),
            resultSet.getBigDecimal("cost_amount")
        ), filtered.parameters().toArray());
    }

    @Override
    public List<CategorySalesVO> category(PageQuery query) {
        QueryFilter filter = queryFilter(query);
        String sql = """
            SELECT TRIM(i.category) AS name, COALESCE(SUM(oi.amount), 0) AS sales_amount
            FROM sales_order o
            JOIN customer c ON c.id = o.customer_id
            LEFT JOIN sys_user u ON u.id = o.created_by
            JOIN sales_order_item oi ON oi.order_id = o.id
            JOIN inventory_item i ON i.id = oi.item_id
            %s
            GROUP BY TRIM(i.category)
            ORDER BY sales_amount DESC
            """.formatted(filter.whereClause());
        return jdbc.query(sql, (resultSet, rowNum) -> new CategorySalesVO(
            resultSet.getString("name"),
            resultSet.getBigDecimal("sales_amount")
        ), filter.parameters().toArray());
    }

    @Override
    public List<CustomerSalesRankVO> customerTop(PageQuery query) {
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
        return jdbc.query(sql, (resultSet, rowNum) -> new CustomerSalesRankVO(
            resultSet.getString("name"),
            resultSet.getBigDecimal("sales_amount")
        ), filter.parameters().toArray());
    }

    @Override
    public PageResult<SalesReportDetailVO> details(PageQuery query) {
        FilteredOrders filtered = filteredOrders(query);
        String groupedSql = """
            SELECT YEAR(order_date) AS report_year,
                   MONTH(order_date) AS report_month,
                   COUNT(*) AS order_count,
                   COALESCE(SUM(sales_amount), 0) AS sales_amount,
                   COALESCE(SUM(cost_amount), 0) AS cost_amount
            FROM (%s) report_orders
            GROUP BY YEAR(order_date), MONTH(order_date)
            """.formatted(filtered.sql());
        long total = jdbc.queryForObject(
            "SELECT COUNT(*) FROM (%s) report_details".formatted(groupedSql),
            Long.class,
            filtered.parameters().toArray()
        );
        List<Object> parameters = new ArrayList<>(filtered.parameters());
        parameters.add(query.getPageSize());
        parameters.add((query.getPage() - 1) * query.getPageSize());
        List<SalesReportDetailVO> records = jdbc.query(groupedSql + """
            ORDER BY report_year DESC, report_month DESC
            LIMIT ? OFFSET ?
            """, (resultSet, rowNum) -> {
            BigDecimal sales = resultSet.getBigDecimal("sales_amount");
            BigDecimal cost = resultSet.getBigDecimal("cost_amount");
            BigDecimal profit = sales.subtract(cost);
            return new SalesReportDetailVO(
                month(resultSet.getInt("report_year"), resultSet.getInt("report_month")),
                resultSet.getLong("order_count"),
                sales,
                cost,
                profit,
                percentage(profit, sales)
            );
        }, parameters.toArray());
        return PageResult.of(total, records, query.getPage(), query.getPageSize());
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
        if (query.getCustomerId() != null) {
            predicates.add("c.id = ?");
            parameters.add(query.getCustomerId());
        } else if (hasText(customer)) {
            predicates.add("c.customer_name LIKE ?");
            parameters.add("%" + customer.trim() + "%");
        }
        if (hasText(query.getCategory())) {
            predicates.add("TRIM(i.category) = ?");
            parameters.add(query.getCategory().trim());
        }
        if (query.getSalespersonId() != null) {
            predicates.add("u.id = ?");
            parameters.add(query.getSalespersonId());
        } else if (hasText(query.getSalesperson())) {
            predicates.add("u.real_name LIKE ?");
            parameters.add("%" + query.getSalesperson().trim() + "%");
        }
        return new QueryFilter(
            predicates.isEmpty() ? "" : "WHERE " + String.join(" AND ", predicates),
            parameters
        );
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
