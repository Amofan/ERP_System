package com.example.erp.lookup.service.impl;

import com.example.erp.common.vo.DictionaryOptionVO;
import com.example.erp.common.vo.LookupOptionVO;
import com.example.erp.lookup.service.LookupService;
import com.example.erp.lookup.vo.ProductLookupVO;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class LookupServiceImpl implements LookupService {
    private final JdbcTemplate jdbc;

    @Override
    public List<LookupOptionVO> customers(String keyword) {
        String term = normalize(keyword);
        return jdbc.query("""
            SELECT id, customer_name, customer_code
            FROM customer
            WHERE status = 'ACTIVE'
              AND (? = '' OR customer_code LIKE CONCAT('%', ?, '%') OR customer_name LIKE CONCAT('%', ?, '%'))
            ORDER BY CASE WHEN ? <> '' AND (customer_code = ? OR customer_name = ?) THEN 0 ELSE 1 END,
                     customer_code, customer_name
            LIMIT 100
            """,
            (resultSet, rowNum) -> new LookupOptionVO(
                resultSet.getLong("id"),
                resultSet.getString("customer_name"),
                resultSet.getString("customer_code"),
                false
            ), term, term, term, term, term, term);
    }

    @Override
    public List<LookupOptionVO> suppliers(String keyword) {
        String term = normalize(keyword);
        return jdbc.query("""
            SELECT id, supplier_name, supplier_code
            FROM supplier
            WHERE status = 'ACTIVE'
              AND (? = '' OR supplier_code LIKE CONCAT('%', ?, '%') OR supplier_name LIKE CONCAT('%', ?, '%'))
            ORDER BY CASE WHEN ? <> '' AND (supplier_code = ? OR supplier_name = ?) THEN 0 ELSE 1 END,
                     supplier_code, supplier_name
            LIMIT 100
            """,
            (resultSet, rowNum) -> new LookupOptionVO(
                resultSet.getLong("id"),
                resultSet.getString("supplier_name"),
                resultSet.getString("supplier_code"),
                false
            ), term, term, term, term, term, term);
    }

    @Override
    public List<ProductLookupVO> products(String keyword) {
        return products(keyword, "1 = 1");
    }

    @Override
    public List<ProductLookupVO> finishedProducts(String keyword) {
        return products(keyword, "item_type = 'FINISHED_GOOD' AND status <> 'DISABLED'");
    }

    @Override
    public List<ProductLookupVO> productionMaterials(String keyword) {
        return products(keyword, "item_type IN ('RAW_MATERIAL','COMPONENT','CONSUMABLE','PACKAGING','OTHER_MATERIAL') AND status <> 'DISABLED'");
    }

    private List<ProductLookupVO> products(String keyword, String typePredicate) {
        String term = normalize(keyword);
        String sql = """
            SELECT id, product_name, sku, unit_cost, COALESCE(available_quantity, 0) AS available_quantity,
                   category, item_type, model_code, series_name, material, color, specification, image_url, unit
            FROM inventory_item
            WHERE (%s)
              AND (? = '' OR sku LIKE CONCAT('%%', ?, '%%') OR product_name LIKE CONCAT('%%', ?, '%%'))
            ORDER BY CASE WHEN ? <> '' AND (sku = ? OR product_name = ?) THEN 0 ELSE 1 END,
                     sku, product_name
            LIMIT 100
            """.formatted(typePredicate);
        return jdbc.query(sql,
            (resultSet, rowNum) -> {
                int availableQuantity = resultSet.getInt("available_quantity");
                return new ProductLookupVO(
                    resultSet.getLong("id"),
                    resultSet.getString("product_name"),
                    resultSet.getString("sku"),
                    resultSet.getBigDecimal("unit_cost"),
                    availableQuantity,
                    resultSet.getString("category"),
                    resultSet.getString("item_type"),
                    resultSet.getString("model_code"),
                    resultSet.getString("series_name"),
                    resultSet.getString("material"),
                    resultSet.getString("color"),
                    resultSet.getString("specification"),
                    resultSet.getString("image_url"),
                    resultSet.getString("unit"),
                    availableQuantity <= 0
                );
            }, term, term, term, term, term, term);
    }

    @Override
    public List<LookupOptionVO> roles(String keyword) {
        String term = normalize(keyword);
        return jdbc.query("""
            SELECT id, role_name, role_code
            FROM sys_role
            WHERE status = 'ACTIVE'
              AND (? = '' OR role_code LIKE CONCAT('%', ?, '%') OR role_name LIKE CONCAT('%', ?, '%'))
            ORDER BY CASE WHEN ? <> '' AND (role_code = ? OR role_name = ?) THEN 0 ELSE 1 END,
                     role_code, role_name
            LIMIT 100
            """,
            (resultSet, rowNum) -> new LookupOptionVO(
                resultSet.getLong("id"),
                resultSet.getString("role_name"),
                resultSet.getString("role_code"),
                false
            ), term, term, term, term, term, term);
    }

    @Override
    public List<LookupOptionVO> departments(String keyword) {
        String term = normalize(keyword);
        return jdbc.query("""
            SELECT id, dept_name
            FROM sys_department
            WHERE ? = '' OR dept_name LIKE CONCAT('%', ?, '%')
            ORDER BY CASE WHEN ? <> '' AND dept_name = ? THEN 0 ELSE 1 END, dept_name
            LIMIT 100
            """,
            (resultSet, rowNum) -> new LookupOptionVO(
                resultSet.getLong("id"),
                resultSet.getString("dept_name"),
                null,
                false
            ), term, term, term, term);
    }

    @Override
    public List<DictionaryOptionVO> categories(String keyword) {
        String term = normalize(keyword);
        return jdbc.query("""
            SELECT category
            FROM (
                SELECT DISTINCT TRIM(category) AS category
                FROM inventory_item
                WHERE category IS NOT NULL
                  AND TRIM(category) <> ''
                  AND (? = '' OR TRIM(category) LIKE CONCAT('%', ?, '%'))
            ) categories
            ORDER BY CASE WHEN ? <> '' AND category = ? THEN 0 ELSE 1 END, category
            LIMIT 100
            """,
            (resultSet, rowNum) -> {
                String category = resultSet.getString("category");
                return new DictionaryOptionVO(category, category);
            }, term, term, term, term);
    }

    @Override
    public List<LookupOptionVO> salespersons(String keyword) {
        String term = normalize(keyword);
        return jdbc.query("""
            SELECT id, real_name, username
            FROM sys_user
            WHERE status = 'ACTIVE'
              AND (? = '' OR username LIKE CONCAT('%', ?, '%') OR real_name LIKE CONCAT('%', ?, '%'))
            ORDER BY CASE WHEN ? <> '' AND (username = ? OR real_name = ?) THEN 0 ELSE 1 END,
                     username, real_name
            LIMIT 100
            """,
            (resultSet, rowNum) -> new LookupOptionVO(
                resultSet.getLong("id"),
                resultSet.getString("real_name"),
                resultSet.getString("username"),
                false
            ), term, term, term, term, term, term);
    }

    private String normalize(String keyword) {
        return keyword == null ? "" : keyword.trim();
    }
}
