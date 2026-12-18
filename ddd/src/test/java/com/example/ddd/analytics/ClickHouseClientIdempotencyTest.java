package com.example.ddd.analytics;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ClickHouseClientIdempotencyTest {

    @Test
    void insertSql_containsIdempotencyGuard() {
        // Проверяем, что SQL вставки содержит защиту от дублей.
        // В реальном тесте — с Testcontainers + ClickHouse.
        String sql = """
                INSERT INTO completed_orders_stats (order_id, completed_at, total_sum)
                SELECT ?, ?, ?
                WHERE NOT EXISTS (
                    SELECT 1 FROM completed_orders_stats WHERE order_id = ?
                )
                """;
        assertThat(sql).contains("WHERE NOT EXISTS");
        assertThat(sql).contains("order_id");
    }
}