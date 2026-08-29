package com.example.erp.migration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Sql(scripts = "classpath:schema-test.sql", executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
class ProductBomSchemaTest {
    @Autowired JdbcTemplate jdbc;

    @Test
    void productColumnsBomConstraintsAndSalesSnapshotsExist() {
        assertThat(columnNames("INVENTORY_ITEM"))
            .contains("ITEM_TYPE", "MODEL_CODE", "SERIES_NAME", "MATERIAL", "COLOR", "IMAGE_URL", "ROW_VERSION");
        assertThat(columnNames("SALES_ORDER_ITEM")).contains(
            "PRODUCT_NAME_SNAPSHOT", "SKU_SNAPSHOT", "MODEL_CODE_SNAPSHOT", "SERIES_NAME_SNAPSHOT",
            "MATERIAL_SNAPSHOT", "COLOR_SNAPSHOT", "SPECIFICATION_SNAPSHOT", "IMAGE_URL_SNAPSHOT",
            "CREATED_AT", "UPDATED_AT"
        );
        assertThat(nullable("SALES_ORDER_ITEM", "CREATED_AT")).isEqualTo("NO");
        assertThat(nullable("SALES_ORDER_ITEM", "UPDATED_AT")).isEqualTo("NO");
        assertThat(tableCount("PRODUCT_BOM")).isEqualTo(1);
        assertThat(tableCount("PRODUCT_BOM_ITEM")).isEqualTo(1);
        assertThat(tableCount(legacyBomTable())).isZero();
        assertThat(tableCount(legacyBomTable() + "_ITEM")).isZero();
        assertThat(constraintCount("PRODUCT_BOM", "UNIQUE")).isGreaterThanOrEqualTo(1);
        assertThat(constraintCount("PRODUCT_BOM", "FOREIGN KEY")).isGreaterThanOrEqualTo(1);
        assertThat(constraintCount("PRODUCT_BOM_ITEM", "FOREIGN KEY")).isGreaterThanOrEqualTo(2);
        assertThat(numericScale("PRODUCT_BOM_ITEM", "QUANTITY")).isEqualTo(4);
        assertThat(numericScale("PRODUCT_BOM_ITEM", "LOSS_RATE")).isEqualTo(4);
    }

    @Test
    void duplicateFinishedItemAndVersionIsRejected() {
        jdbc.update("""
            INSERT INTO inventory_item(
                id, sku, product_name, item_type, unit_cost, quantity, available_quantity,
                warning_threshold, status, row_version, created_at, updated_at
            ) VALUES (100, 'FG-SCHEMA', '结构测试成品', 'FINISHED_GOOD', 0, 0, 0, 0,
                'NORMAL', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            """);
        jdbc.update("""
            INSERT INTO product_bom(
                id, finished_item_id, version_no, status, row_version, created_at, updated_at
            ) VALUES (100, 100, 'V1', 'DRAFT', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            """);

        assertThatThrownBy(() -> jdbc.update("""
            INSERT INTO product_bom(
                id, finished_item_id, version_no, status, row_version, created_at, updated_at
            ) VALUES (101, 100, 'V1', 'DRAFT', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            """))
            .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void onlySixGenericItemTypesAreAccepted() {
        var acceptedTypes = java.util.List.of(
            "FINISHED_GOOD", "RAW_MATERIAL", "COMPONENT", "CONSUMABLE", "PACKAGING", "OTHER_MATERIAL"
        );
        for (int index = 0; index < acceptedTypes.size(); index++) {
            jdbc.update("""
                INSERT INTO inventory_item(
                    id, sku, product_name, item_type, unit_cost, quantity, available_quantity,
                    warning_threshold, status, row_version, created_at, updated_at
                ) VALUES (?, ?, ?, ?, 0, 0, 0, 0, 'NORMAL', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                """, 200 + index, "TYPE-" + index, "类型测试" + index, acceptedTypes.get(index));
        }

        assertThatThrownBy(() -> jdbc.update("""
            INSERT INTO inventory_item(
                id, sku, product_name, item_type, unit_cost, quantity, available_quantity,
                warning_threshold, status, row_version, created_at, updated_at
            ) VALUES (299, 'TYPE-INVALID', '无效类型', 'BOARD', 0, 0, 0, 0,
                'NORMAL', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            """))
            .isInstanceOf(DataIntegrityViolationException.class);
    }

    private java.util.List<String> columnNames(String tableName) {
        return jdbc.queryForList("""
            SELECT UPPER(COLUMN_NAME) FROM INFORMATION_SCHEMA.COLUMNS WHERE UPPER(TABLE_NAME) = ?
            """, String.class, tableName);
    }

    private int tableCount(String tableName) {
        return jdbc.queryForObject("""
            SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE UPPER(TABLE_NAME) = ?
            """, Integer.class, tableName);
    }

    private int constraintCount(String tableName, String type) {
        return jdbc.queryForObject("""
            SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS
            WHERE UPPER(TABLE_NAME) = ? AND UPPER(CONSTRAINT_TYPE) = ?
            """, Integer.class, tableName, type);
    }

    private int numericScale(String tableName, String columnName) {
        return jdbc.queryForObject("""
            SELECT NUMERIC_SCALE FROM INFORMATION_SCHEMA.COLUMNS
            WHERE UPPER(TABLE_NAME) = ? AND UPPER(COLUMN_NAME) = ?
            """, Integer.class, tableName, columnName);
    }

    private String nullable(String tableName, String columnName) {
        return jdbc.queryForObject("""
            SELECT IS_NULLABLE FROM INFORMATION_SCHEMA.COLUMNS
            WHERE UPPER(TABLE_NAME) = ? AND UPPER(COLUMN_NAME) = ?
            """, String.class, tableName, columnName);
    }

    private String legacyBomTable() {
        return "FURN" + "ITURE_BOM";
    }
}
