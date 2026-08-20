package com.example.erp;

import com.example.erp.finance.mapper.ReceivableMapper;
import com.example.erp.inventory.mapper.InventoryItemMapper;
import org.apache.ibatis.annotations.Update;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@EnabledIfEnvironmentVariable(named = "MYSQL_TEST_URL", matches = ".+")
class AtomicUpdateMySqlRegressionTest {
    private static final Pattern MYBATIS_PARAMETER = Pattern.compile("#\\{([a-zA-Z][a-zA-Z0-9]*)}");

    @Test
    void fullPaymentMarksReceivablePaid() throws Exception {
        inRolledBackTransaction(connection -> {
            execute(connection, """
                UPDATE receivable
                SET receivable_amount = 100, received_amount = 0,
                    outstanding_amount = 100, status = 'UNPAID'
                WHERE id = 1
                """);

            int updated = executeMapperUpdate(
                connection,
                ReceivableMapper.class.getMethod(
                    "receiveIfOutstanding", Long.class, BigDecimal.class),
                Map.of("id", 1L, "amount", new BigDecimal("100.00"))
            );

            assertEquals(1, updated);
            try (PreparedStatement statement = connection.prepareStatement("""
                    SELECT received_amount, outstanding_amount, status
                    FROM receivable WHERE id = 1
                    """);
                 ResultSet result = statement.executeQuery()) {
                assertTrue(result.next());
                assertEquals(0, new BigDecimal("100.00").compareTo(result.getBigDecimal("received_amount")));
                assertEquals(0, BigDecimal.ZERO.compareTo(result.getBigDecimal("outstanding_amount")));
                assertEquals("PAID", result.getString("status"));
            }
        });
    }

    @Test
    void stockIncreaseLandingOnWarningThresholdStaysWarning() throws Exception {
        inRolledBackTransaction(connection -> {
            resetInventory(connection, 39, 40);

            int updated = executeMapperUpdate(
                connection,
                InventoryItemMapper.class.getMethod("increaseStock", Long.class, int.class),
                Map.of("id", 1L, "quantity", 1)
            );

            assertEquals(1, updated);
            assertInventory(connection, 40, "WARNING");
        });
    }

    @Test
    void stockDecreaseRemainingAboveWarningThresholdStaysNormal() throws Exception {
        inRolledBackTransaction(connection -> {
            resetInventory(connection, 42, 40);

            int updated = executeMapperUpdate(
                connection,
                InventoryItemMapper.class.getMethod("decreaseStockIfAvailable", Long.class, int.class),
                Map.of("id", 1L, "quantity", 1)
            );

            assertEquals(1, updated);
            assertInventory(connection, 41, "NORMAL");
        });
    }

    private static void inRolledBackTransaction(SqlAction action) throws Exception {
        try (Connection connection = DriverManager.getConnection(
            System.getenv("MYSQL_TEST_URL"),
            System.getenv("MYSQL_TEST_USERNAME"),
            System.getenv("MYSQL_TEST_PASSWORD")
        )) {
            connection.setAutoCommit(false);
            try {
                action.run(connection);
            } finally {
                connection.rollback();
            }
        }
    }

    private static int executeMapperUpdate(
        Connection connection,
        Method mapperMethod,
        Map<String, Object> parameters
    ) throws SQLException {
        PreparedSql preparedSql = prepareSql(mapperMethod);
        try (PreparedStatement statement = connection.prepareStatement(preparedSql.sql())) {
            for (int index = 0; index < preparedSql.parameterNames().size(); index++) {
                statement.setObject(index + 1, parameters.get(preparedSql.parameterNames().get(index)));
            }
            return statement.executeUpdate();
        }
    }

    private static PreparedSql prepareSql(Method mapperMethod) {
        Update update = mapperMethod.getAnnotation(Update.class);
        String annotatedSql = String.join(" ", update.value());
        Matcher matcher = MYBATIS_PARAMETER.matcher(annotatedSql);
        List<String> parameterNames = new ArrayList<>();
        StringBuilder jdbcSql = new StringBuilder();
        while (matcher.find()) {
            parameterNames.add(matcher.group(1));
            matcher.appendReplacement(jdbcSql, "?");
        }
        matcher.appendTail(jdbcSql);
        return new PreparedSql(jdbcSql.toString(), parameterNames);
    }

    private static void resetInventory(Connection connection, int availableQuantity, int warningThreshold)
        throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE inventory_item
                SET quantity = ?, available_quantity = ?, warning_threshold = ?, status = 'NORMAL'
                WHERE id = 1
                """)) {
            statement.setInt(1, availableQuantity);
            statement.setInt(2, availableQuantity);
            statement.setInt(3, warningThreshold);
            assertEquals(1, statement.executeUpdate());
        }
    }

    private static void assertInventory(Connection connection, int availableQuantity, String status)
        throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT quantity, available_quantity, status FROM inventory_item WHERE id = 1
                """);
             ResultSet result = statement.executeQuery()) {
            assertTrue(result.next());
            assertEquals(availableQuantity, result.getInt("quantity"));
            assertEquals(availableQuantity, result.getInt("available_quantity"));
            assertEquals(status, result.getString("status"));
        }
    }

    private static void execute(Connection connection, String sql) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            assertEquals(1, statement.executeUpdate());
        }
    }

    private record PreparedSql(String sql, List<String> parameterNames) {
    }

    @FunctionalInterface
    private interface SqlAction {
        void run(Connection connection) throws Exception;
    }
}
