package com.example.ddd.analytics;

import org.springframework.stereotype.Service;

import java.time.LocalDate;

/**
 * Query-модель CQRS: только чтение аналитических данных из ClickHouse.
 * Ничего не пишет в PostgreSQL и не меняет состояние.
 */
@Service
public class OrderReportQueryService {

    private final ClickHouseClient clickHouse;

    public OrderReportQueryService(ClickHouseClient clickHouse) {
        this.clickHouse = clickHouse;
    }

    public ClickHouseClient.ReportRow getCompletedReport(LocalDate from, LocalDate to) {
        try {
            return clickHouse.queryReport(from, to);
        } catch (Exception e) {
            throw new IllegalStateException("Не удалось получить отчёт: " + e.getMessage(), e);
        }
    }
}