package com.example.erp.migration;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.flywaydb.core.api.output.MigrateResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.testcontainers.containers.MySQLContainer;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@EnabledIfSystemProperty(named = "test", matches = ".*FlywayMigrationMySqlTest.*")
class FlywayMigrationMySqlTest {
    private static final String MYSQL_IMAGE = "mysql:8.4";
    private static final String MIGRATION_LOCATION = "classpath:db/migration";

    @Test
    void emptyDatabaseMigratesThroughV1AndV2() throws Exception {
        assertMigrationResourcesPresent();
        try (MySQLContainer<?> mysql = newDisposableMySql()) {
            mysql.start();
            Flyway flyway = flyway(mysql, false);

            MigrateResult result = flyway.migrate();

            assertEquals(2, result.migrationsExecuted);
            assertSuccessfulMigration(mysql, "1", "SQL");
            assertSuccessfulMigration(mysql, "2", "SQL");
            LocalDateTime createdAt = LocalDateTime.parse("2026-08-14T09:30:00");
            LocalDateTime updatedAt = LocalDateTime.parse("2026-08-14T10:45:00");
            long orderId = insertOrder(mysql, createdAt, updatedAt);
            long itemRowId = insertMigratedOrderItem(mysql, orderId, createdAt, updatedAt);
            assertTimestampColumnsNotNull(mysql);
            assertItemTimestampsPresent(mysql, itemRowId);
            flyway.validate();
        }
    }

    @Test
    void nonEmptyDatabaseBaselinesV1AndBackfillsExistingOrderItem() throws Exception {
        assertMigrationResourcesPresent();
        try (MySQLContainer<?> mysql = newDisposableMySql()) {
            mysql.start();
            executeV1WithoutFlywayHistory(mysql);
            LocalDateTime createdAt = LocalDateTime.parse("2026-08-13T08:15:00");
            LocalDateTime updatedAt = LocalDateTime.parse("2026-08-14T16:20:00");
            long orderId = insertOrder(mysql, createdAt, updatedAt);
            long itemRowId = insertLegacyOrderItem(mysql, orderId);
            assertEquals(0, countHistoryTable(mysql));

            Flyway flyway = flyway(mysql, true);
            MigrateResult result = flyway.migrate();

            assertEquals(1, result.migrationsExecuted);
            assertSuccessfulMigration(mysql, "1", "BASELINE");
            assertSuccessfulMigration(mysql, "2", "SQL");
            assertTimestampColumnsNotNull(mysql);
            assertItemTimestamps(mysql, itemRowId, createdAt, updatedAt);
            flyway.validate();
        }
    }

    @Test
    void freshComposeSchemaAndSeedUseParentOrderTimestamps() throws Exception {
        try (MySQLContainer<?> mysql = newDisposableMySql()) {
            mysql.start();
            executeComposeSql(mysql, "schema.sql");
            executeComposeSql(mysql, "permission.sql");
            executeComposeSql(mysql, "data.sql");

            assertEquals(7, countSeededOrderItems(mysql));
            assertEquals(0, countSeededOrderItemTimestampMismatches(mysql));
        }
    }

    private static MySQLContainer<?> newDisposableMySql() {
        return new MySQLContainer<>(MYSQL_IMAGE)
            .withDatabaseName("erp")
            .withUsername("erp_test")
            .withPassword("erp_test_password");
    }

    private static void assertMigrationResourcesPresent() {
        assertTrue(
            new ClassPathResource("db/migration/V1__baseline_schema.sql").exists(),
            "V1 baseline migration must exist"
        );
        assertTrue(
            new ClassPathResource("db/migration/V2__sales_order_item_timestamps.sql").exists(),
            "V2 timestamp migration must exist"
        );
    }

    private static Flyway flyway(MySQLContainer<?> mysql, boolean baselineOnMigrate) {
        return Flyway.configure()
            .dataSource(mysql.getJdbcUrl(), mysql.getUsername(), mysql.getPassword())
            .locations(MIGRATION_LOCATION)
            .baselineOnMigrate(baselineOnMigrate)
            .baselineVersion(MigrationVersion.fromVersion("1"))
            .load();
    }

    private static void executeV1WithoutFlywayHistory(MySQLContainer<?> mysql) throws SQLException {
        try (Connection connection = connection(mysql)) {
            ScriptUtils.executeSqlScript(
                connection,
                new ClassPathResource("db/migration/V1__baseline_schema.sql")
            );
        }
    }

    private static void executeComposeSql(MySQLContainer<?> mysql, String filename) throws SQLException {
        Path script = composeSqlPath(filename);
        try (Connection connection = rootConnection(mysql)) {
            ScriptUtils.executeSqlScript(connection, new FileSystemResource(script));
        }
    }

    private static Path composeSqlPath(String filename) {
        Path module = Path.of(System.getProperty("user.dir")).toAbsolutePath().normalize();
        Path script = module.resolve("..").resolve("sql").resolve(filename).normalize();
        assertTrue(Files.isRegularFile(script), () -> "Compose SQL script must exist: " + script);
        return script;
    }

    private static long insertOrder(
        MySQLContainer<?> mysql,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
    ) throws SQLException {
        try (Connection connection = connection(mysql)) {
            execute(connection, """
                INSERT INTO customer (
                    customer_code, customer_name, status, created_at, updated_at
                ) VALUES ('C-MIGRATION', 'Migration Customer', 'ACTIVE', ?, ?)
                """, createdAt, updatedAt);
            execute(connection, """
                INSERT INTO inventory_item (
                    sku, product_name, unit_cost, quantity, available_quantity,
                    warning_threshold, status, created_at, updated_at
                ) VALUES ('SKU-MIGRATION', 'Migration Item', 10.00, 5, 5, 1, 'NORMAL', ?, ?)
                """, createdAt, updatedAt);
            try (PreparedStatement statement = connection.prepareStatement("""
                    INSERT INTO sales_order (
                        order_no, customer_id, total_amount, order_date, status,
                        created_at, updated_at
                    ) VALUES ('SO-MIGRATION', 1, 10.00, '2026-08-14', 'PENDING_REVIEW', ?, ?)
                    """, Statement.RETURN_GENERATED_KEYS)) {
                statement.setObject(1, createdAt);
                statement.setObject(2, updatedAt);
                assertEquals(1, statement.executeUpdate());
                return generatedId(statement);
            }
        }
    }

    private static long insertLegacyOrderItem(MySQLContainer<?> mysql, long orderId) throws SQLException {
        try (Connection connection = connection(mysql);
             PreparedStatement statement = connection.prepareStatement("""
                 INSERT INTO sales_order_item (
                     order_id, item_id, quantity, unit_price, discount, amount
                 ) VALUES (?, 1, 1, 10.00, 100.00, 10.00)
                 """, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, orderId);
            assertEquals(1, statement.executeUpdate());
            return generatedId(statement);
        }
    }

    private static long insertMigratedOrderItem(
        MySQLContainer<?> mysql,
        long orderId,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
    ) throws SQLException {
        try (Connection connection = connection(mysql);
             PreparedStatement statement = connection.prepareStatement("""
                 INSERT INTO sales_order_item (
                     order_id, item_id, quantity, unit_price, discount, amount,
                     created_at, updated_at
                 ) VALUES (?, 1, 1, 10.00, 100.00, 10.00, ?, ?)
                 """, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, orderId);
            statement.setObject(2, createdAt);
            statement.setObject(3, updatedAt);
            assertEquals(1, statement.executeUpdate());
            return generatedId(statement);
        }
    }

    private static void assertTimestampColumnsNotNull(MySQLContainer<?> mysql) throws SQLException {
        try (Connection connection = connection(mysql);
             PreparedStatement statement = connection.prepareStatement("""
                 SELECT COUNT(*)
                 FROM information_schema.columns
                 WHERE table_schema = DATABASE()
                   AND table_name = 'sales_order_item'
                   AND column_name IN ('created_at', 'updated_at')
                   AND is_nullable = 'NO'
                 """);
             ResultSet result = statement.executeQuery()) {
            assertTrue(result.next());
            assertEquals(2, result.getInt(1));
        }
    }

    private static void assertItemTimestampsPresent(MySQLContainer<?> mysql, long itemRowId)
        throws SQLException {
        try (Connection connection = connection(mysql);
             PreparedStatement statement = connection.prepareStatement("""
                 SELECT created_at, updated_at FROM sales_order_item WHERE id = ?
                 """)) {
            statement.setLong(1, itemRowId);
            try (ResultSet result = statement.executeQuery()) {
                assertTrue(result.next());
                assertNotNull(result.getTimestamp("created_at"));
                assertNotNull(result.getTimestamp("updated_at"));
            }
        }
    }

    private static void assertItemTimestamps(
        MySQLContainer<?> mysql,
        long itemRowId,
        LocalDateTime expectedCreatedAt,
        LocalDateTime expectedUpdatedAt
    ) throws SQLException {
        try (Connection connection = connection(mysql);
             PreparedStatement statement = connection.prepareStatement("""
                 SELECT created_at, updated_at FROM sales_order_item WHERE id = ?
                 """)) {
            statement.setLong(1, itemRowId);
            try (ResultSet result = statement.executeQuery()) {
                assertTrue(result.next());
                assertEquals(expectedCreatedAt, result.getTimestamp("created_at").toLocalDateTime());
                assertEquals(expectedUpdatedAt, result.getTimestamp("updated_at").toLocalDateTime());
            }
        }
    }

    private static void assertSuccessfulMigration(
        MySQLContainer<?> mysql,
        String version,
        String type
    ) throws SQLException {
        try (Connection connection = connection(mysql);
             PreparedStatement statement = connection.prepareStatement("""
                 SELECT COUNT(*)
                 FROM flyway_schema_history
                 WHERE version = ? AND type = ? AND success = 1
                 """)) {
            statement.setString(1, version);
            statement.setString(2, type);
            try (ResultSet result = statement.executeQuery()) {
                assertTrue(result.next());
                assertEquals(1, result.getInt(1));
            }
        }
    }

    private static int countHistoryTable(MySQLContainer<?> mysql) throws SQLException {
        try (Connection connection = connection(mysql);
             PreparedStatement statement = connection.prepareStatement("""
                 SELECT COUNT(*)
                 FROM information_schema.tables
                 WHERE table_schema = DATABASE() AND table_name = 'flyway_schema_history'
                 """);
             ResultSet result = statement.executeQuery()) {
            assertTrue(result.next());
            return result.getInt(1);
        }
    }

    private static int countSeededOrderItems(MySQLContainer<?> mysql) throws SQLException {
        return queryCount(mysql, "SELECT COUNT(*) FROM sales_order_item");
    }

    private static int countSeededOrderItemTimestampMismatches(MySQLContainer<?> mysql) throws SQLException {
        return queryCount(mysql, """
            SELECT COUNT(*)
            FROM sales_order_item soi
            JOIN sales_order so ON so.id = soi.order_id
            WHERE soi.created_at IS NULL
               OR soi.updated_at IS NULL
               OR soi.created_at <> so.created_at
               OR soi.updated_at <> so.updated_at
            """);
    }

    private static int queryCount(MySQLContainer<?> mysql, String sql) throws SQLException {
        try (Connection connection = connection(mysql);
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            assertTrue(result.next());
            return result.getInt(1);
        }
    }

    private static Connection connection(MySQLContainer<?> mysql) throws SQLException {
        return DriverManager.getConnection(mysql.getJdbcUrl(), mysql.getUsername(), mysql.getPassword());
    }

    private static Connection rootConnection(MySQLContainer<?> mysql) throws SQLException {
        return DriverManager.getConnection(mysql.getJdbcUrl(), "root", mysql.getPassword());
    }

    private static void execute(
        Connection connection,
        String sql,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
    ) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, createdAt);
            statement.setObject(2, updatedAt);
            assertEquals(1, statement.executeUpdate());
        }
    }

    private static long generatedId(PreparedStatement statement) throws SQLException {
        try (ResultSet keys = statement.getGeneratedKeys()) {
            assertTrue(keys.next());
            return keys.getLong(1);
        }
    }
}
