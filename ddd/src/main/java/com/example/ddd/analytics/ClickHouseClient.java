package com.example.ddd.analytics;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Component
public class ClickHouseClient implements CompletedOrderReportQuery {

    private final String url;
    private final String username;
    private final String password;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ClickHouseClient(
            @Value("${clickhouse.url}") String url,
            @Value("${clickhouse.username}") String username,
            @Value("${clickhouse.password}") String password
    ) {
        this.url = url;
        this.username = username;
        this.password = password;
    }

    public void insertCompletedOrder(String payloadJson) throws Exception {
        JsonNode node = objectMapper.readTree(payloadJson);
        long orderId = node.get("orderId").asLong();
        String completedAt = node.get("completedAt").asText();
        BigDecimal totalSum = new BigDecimal(node.get("totalSum").asText());

        String sql = """
                INSERT INTO completed_orders_stats (order_id, completed_at, total_sum)
                SELECT ?, ?, ?
                WHERE NOT EXISTS (
                    SELECT 1 FROM completed_orders_stats WHERE order_id = ?
                )
                """;
        try (Connection conn = DriverManager.getConnection(url, username, password);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            LocalDateTime ts = LocalDateTime.parse(completedAt);
            ps.setLong(1, orderId);
            ps.setTimestamp(2, Timestamp.valueOf(ts));
            ps.setBigDecimal(3, totalSum);
            ps.setLong(4, orderId);
            ps.executeUpdate();
        }
    }

    @Override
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
}