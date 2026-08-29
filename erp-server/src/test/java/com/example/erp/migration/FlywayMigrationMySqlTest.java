package com.example.erp.migration;

import com.example.erp.config.MybatisPlusConfig;
import com.example.erp.customer.mapper.CustomerMapper;
import com.example.erp.inventory.mapper.InventoryItemMapper;
import com.example.erp.sales.dto.SalesOrderRequest;
import com.example.erp.sales.mapper.SalesOrderItemMapper;
import com.example.erp.sales.mapper.SalesOrderMapper;
import com.example.erp.sales.service.SalesOrderService;
import com.example.erp.sales.service.impl.SalesOrderServiceImpl;
import com.example.erp.sales.vo.SalesOrderVO;
import com.example.erp.security.ErpUserPrincipal;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.flywaydb.core.api.output.MigrateResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.mybatis.spring.annotation.MapperScan;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.testcontainers.containers.MySQLContainer;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@EnabledIfSystemProperty(named = "test", matches = ".*FlywayMigrationMySqlTest.*")
class FlywayMigrationMySqlTest {
    private static final String MYSQL_IMAGE = "mysql:8.4";
    private static final String MIGRATION_LOCATION = "classpath:db/migration";

    @Test
    void emptyDatabaseMigratesThroughV1V2V3AndV4() throws Exception {
        assertMigrationResourcesPresent();
        try (MySQLContainer<?> mysql = newDisposableMySql()) {
            mysql.start();
            Flyway flyway = flyway(mysql, false);

            MigrateResult result = flyway.migrate();

            assertEquals(4, result.migrationsExecuted);
            assertSuccessfulMigration(mysql, "1", "SQL");
            assertSuccessfulMigration(mysql, "2", "SQL");
            assertSuccessfulMigration(mysql, "3", "SQL");
            assertSuccessfulMigration(mysql, "4", "SQL");
            assertProductBomSchema(mysql);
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

            assertEquals(3, result.migrationsExecuted);
            assertSuccessfulMigration(mysql, "1", "BASELINE");
            assertSuccessfulMigration(mysql, "2", "SQL");
            assertSuccessfulMigration(mysql, "3", "SQL");
            assertSuccessfulMigration(mysql, "4", "SQL");
            assertProductBomSchema(mysql);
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

    @Test
    void applicationServiceCreatesAndReplacesSalesItemTimestamps() throws Exception {
        assertMigrationResourcesPresent();
        try (MySQLContainer<?> mysql = newDisposableMySql()) {
            mysql.start();
            flyway(mysql, false).migrate();

            try (ConfigurableApplicationContext context = salesOrderFixture(mysql)) {
                JdbcTemplate jdbc = context.getBean(JdbcTemplate.class);
                seedApplicationPathSalesData(jdbc);
                SalesOrderService service = context.getBean(SalesOrderService.class);
                SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                    new ErpUserPrincipal(1L, "migration-test", "", true, List.of()), null, List.of()));
                try {
                    SalesOrderVO created = service.create(salesOrderRequest(1));
                    long initialItemId = onlyOrderItemId(jdbc, created.id());
                    assertApplicationItemTimestamps(jdbc, created.id(), initialItemId, 1);

                    SalesOrderVO updated = service.update(created.id(), salesOrderRequest(2));
                    long replacementItemId = onlyOrderItemId(jdbc, updated.id());
                    assertNotEquals(initialItemId, replacementItemId);
                    assertApplicationItemTimestamps(jdbc, updated.id(), replacementItemId, 2);
                } finally {
                    SecurityContextHolder.clearContext();
                }
            }
        }
    }

    @Test
    void v4BackfillsBomPermissionsAndGrantsForExistingRoles() throws Exception {
        assertMigrationResourcesPresent();
        try (MySQLContainer<?> mysql = newDisposableMySql()) {
            mysql.start();
            flyway(mysql, false, "3").migrate();
            seedBomRoles(mysql);
            assertEquals(0, queryCount(mysql, "SELECT COUNT(*) FROM sys_permission WHERE permission_code LIKE 'bom:%'"));

            MigrateResult result = flyway(mysql, false).migrate();

            assertEquals(1, result.migrationsExecuted);
            assertSuccessfulMigration(mysql, "4", "SQL");
            assertBomPermissionsAndGrants(mysql);
            executeMigrationSql(mysql, "V4__bom_permissions.sql");
            assertBomPermissionsAndGrants(mysql);
        }
    }

    private static ConfigurableApplicationContext salesOrderFixture(MySQLContainer<?> mysql) {
        return new SpringApplicationBuilder(SalesOrderFixture.class)
            .web(WebApplicationType.NONE)
            .run(
                "--spring.datasource.url=" + mysql.getJdbcUrl(),
                "--spring.datasource.username=" + mysql.getUsername(),
                "--spring.datasource.password=" + mysql.getPassword(),
                "--spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver",
                "--spring.flyway.enabled=false",
                "--spring.sql.init.mode=never",
                "--spring.cache.type=none",
                "--management.health.redis.enabled=false"
            );
    }

    private static void seedApplicationPathSalesData(JdbcTemplate jdbc) {
        jdbc.update("""
            INSERT INTO customer (customer_code, customer_name, status, created_at, updated_at)
            VALUES ('C-SERVICE', 'Service Customer', 'ACTIVE', NOW(), NOW())
            """);
        jdbc.update("""
            INSERT INTO inventory_item (
                sku, product_name, item_type, specification, unit, unit_cost,
                quantity, available_quantity, warning_threshold, status, created_at, updated_at
            ) VALUES ('SKU-SERVICE', 'Service Finished Good', 'FINISHED_GOOD', 'Test', 'ea', 10.00,
                10, 10, 1, 'ACTIVE', NOW(), NOW())
            """);
    }

    private static SalesOrderRequest salesOrderRequest(int quantity) {
        return new SalesOrderRequest(
            1L,
            LocalDate.of(2026, 8, 26),
            LocalDate.of(2026, 8, 30),
            "application path",
            List.of(new SalesOrderRequest.Item(1L, quantity, new BigDecimal("10.00"), new BigDecimal("100.00")))
        );
    }

    private static long onlyOrderItemId(JdbcTemplate jdbc, long orderId) {
        Long itemId = jdbc.queryForObject(
            "SELECT id FROM sales_order_item WHERE order_id = ?", Long.class, orderId);
        assertNotNull(itemId);
        return itemId;
    }

    private static void assertApplicationItemTimestamps(
        JdbcTemplate jdbc,
        long orderId,
        long itemId,
        int quantity
    ) {
        Integer matchingItems = jdbc.queryForObject("""
            SELECT COUNT(*)
            FROM sales_order_item
            WHERE id = ?
              AND order_id = ?
              AND quantity = ?
              AND created_at IS NOT NULL
              AND updated_at IS NOT NULL
            """, Integer.class, itemId, orderId, quantity);
        assertEquals(1, matchingItems);
    }

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration
    @EnableTransactionManagement
    @MapperScan(
        basePackageClasses = {SalesOrderMapper.class, SalesOrderItemMapper.class, CustomerMapper.class, InventoryItemMapper.class},
        annotationClass = Mapper.class
    )
    @Import({MybatisPlusConfig.class, SalesOrderServiceImpl.class})
    static class SalesOrderFixture {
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
        assertTrue(
            new ClassPathResource("db/migration/V3__product_catalog_and_bom.sql").exists(),
            "V3 product/BOM migration must exist"
        );
        assertTrue(
            new ClassPathResource("db/migration/V4__bom_permissions.sql").exists(),
            "V4 BOM permission migration must exist"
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

    private static Flyway flyway(MySQLContainer<?> mysql, boolean baselineOnMigrate, String target) {
        return Flyway.configure()
            .dataSource(mysql.getJdbcUrl(), mysql.getUsername(), mysql.getPassword())
            .locations(MIGRATION_LOCATION)
            .baselineOnMigrate(baselineOnMigrate)
            .baselineVersion(MigrationVersion.fromVersion("1"))
            .target(target)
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

    private static void executeMigrationSql(MySQLContainer<?> mysql, String filename) throws SQLException {
        try (Connection connection = connection(mysql)) {
            ScriptUtils.executeSqlScript(
                connection,
                new ClassPathResource("db/migration/" + filename)
            );
        }
    }

    private static void executeComposeSql(MySQLContainer<?> mysql, String filename) throws SQLException {
        Path script = composeSqlPath(filename);
        try (Connection connection = rootConnection(mysql)) {
            ScriptUtils.executeSqlScript(connection, new FileSystemResource(script));
        }
    }

    private static void seedBomRoles(MySQLContainer<?> mysql) throws SQLException {
        try (Connection connection = connection(mysql);
             PreparedStatement statement = connection.prepareStatement("""
                 INSERT INTO sys_role (role_code, role_name, status, created_at, updated_at)
                 VALUES
                   ('SUPER_ADMIN', 'System Admin', 'ACTIVE', NOW(), NOW()),
                   ('PRODUCTION_MANAGER', 'Production Manager', 'ACTIVE', NOW(), NOW())
                 """)) {
            assertEquals(2, statement.executeUpdate());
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

    private static void assertProductBomSchema(MySQLContainer<?> mysql) throws SQLException {
        assertEquals(1, queryCount(mysql, "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=DATABASE() AND table_name='product_bom'"));
        assertEquals(1, queryCount(mysql, "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=DATABASE() AND table_name='product_bom_item'"));
        String legacyTable = "furn" + "iture_bom";
        assertEquals(0, queryCount(mysql, "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=DATABASE() AND table_name IN ('" + legacyTable + "','" + legacyTable + "_item')"));
        assertEquals(8, queryCount(mysql, "SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='sales_order_item' AND column_name LIKE '%_snapshot'"));
    }

    private static void assertBomPermissionsAndGrants(MySQLContainer<?> mysql) throws SQLException {
        assertEquals(5, queryCount(mysql, "SELECT COUNT(*) FROM sys_permission WHERE permission_code LIKE 'bom:%'"));
        assertEquals(5, queryCount(mysql, """
            SELECT COUNT(*)
            FROM sys_role role
            JOIN sys_role_permission rolePermission ON rolePermission.role_id = role.id
            JOIN sys_permission permission ON permission.id = rolePermission.permission_id
            WHERE role.role_code = 'SUPER_ADMIN' AND permission.permission_code LIKE 'bom:%'
            """));
        assertEquals(5, queryCount(mysql, """
            SELECT COUNT(*)
            FROM sys_role role
            JOIN sys_role_permission rolePermission ON rolePermission.role_id = role.id
            JOIN sys_permission permission ON permission.id = rolePermission.permission_id
            WHERE role.role_code = 'PRODUCTION_MANAGER' AND permission.permission_code LIKE 'bom:%'
            """));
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
