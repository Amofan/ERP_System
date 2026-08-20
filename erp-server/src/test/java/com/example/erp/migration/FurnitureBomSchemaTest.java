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
class FurnitureBomSchemaTest {
    @Autowired JdbcTemplate jdbc;

    @Test
    void furnitureProductColumnsAndBomConstraintsExist() {
        assertThat(columnNames("INVENTORY_ITEM"))
            .contains("ITEM_TYPE", "MODEL_CODE", "SERIES_NAME", "MATERIAL", "COLOR", "IMAGE_URL", "ROW_VERSION");
        assertThat(tableCount("FURNITURE_BOM")).isEqualTo(1);
        assertThat(tableCount("FURNITURE_BOM_ITEM")).isEqualTo(1);
        assertThat(constraintCount("FURNITURE_BOM", "UNIQUE")).isGreaterThanOrEqualTo(1);
        assertThat(constraintCount("FURNITURE_BOM", "FOREIGN KEY")).isGreaterThanOrEqualTo(1);
        assertThat(constraintCount("FURNITURE_BOM_ITEM", "FOREIGN KEY")).isGreaterThanOrEqualTo(2);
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
            INSERT INTO furniture_bom(
                id, finished_item_id, version_no, status, row_version, created_at, updated_at
            ) VALUES (100, 100, 'V1', 'DRAFT', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            """);

        assertThatThrownBy(() -> jdbc.update("""
            INSERT INTO furniture_bom(
                id, finished_item_id, version_no, status, row_version, created_at, updated_at
            ) VALUES (101, 100, 'V1', 'DRAFT', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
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
}
