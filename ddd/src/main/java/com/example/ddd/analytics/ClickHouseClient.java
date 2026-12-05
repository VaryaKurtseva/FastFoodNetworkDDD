package com.example.ddd.analytics;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Component
public class ClickHouseClient {

    private final String url;
    private final ObjectMapper objectMapper = new ObjectMapper();


    private final String username;
    private final String password;

    public ClickHouseClient(
            @Value("${clickhouse.url}") String url,
            @Value("${clickhouse.username}") String username,
            @Value("${clickhouse.password}") String password
    ) {
        this.url = url;
        this.username = username;
        this.password = password;

        System.out.println("ClickHouse URL: " + url);
        System.out.println("ClickHouse username: " + username);
    }

    /** Вставка одной строки в completed_orders_stats. */
    public void insertCompletedOrder(String payloadJson) throws Exception {
        JsonNode node = objectMapper.readTree(payloadJson);
        long orderId = node.get("orderId").asLong();
        String completedAt = node.get("completedAt").asText(); // ISO
        BigDecimal totalSum = new BigDecimal(node.get("totalSum").asText());

        String sql = "INSERT INTO completed_orders_stats (order_id, completed_at, total_sum) VALUES (?, ?, ?)";
        try (Connection conn = DriverManager.getConnection(url, username, password);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, orderId);
            ps.setTimestamp(2, Timestamp.valueOf(LocalDateTime.parse(completedAt)));
            ps.setBigDecimal(3, totalSum);
            ps.executeUpdate();
        }
    }

    /** Отчёт за период: количество и сумма. */
    public ReportRow queryReport(LocalDate from, LocalDate to) throws Exception {
        String sql = """
                SELECT count() AS cnt, sum(total_sum) AS total
                FROM completed_orders_stats
                WHERE completed_at >= ? AND completed_at < ?
                """;
        try (Connection conn = DriverManager.getConnection(url, username, password);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(from.atStartOfDay()));
            ps.setTimestamp(2, Timestamp.valueOf(to.plusDays(1).atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    long cnt = rs.getLong("cnt");
                    BigDecimal total = rs.getBigDecimal("total");
                    return new ReportRow(cnt, total == null ? BigDecimal.ZERO : total);
                }
            }
        }
        return new ReportRow(0, BigDecimal.ZERO);
    }

    public record ReportRow(long count, BigDecimal totalSum) {}
}
