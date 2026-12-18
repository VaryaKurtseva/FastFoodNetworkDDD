package com.example.ddd.analytics;

import org.springframework.stereotype.Service;

import java.time.LocalDate;

/**
 * Query-модель CQRS: только чтение аналитических данных.
 * Зависит от порта CompletedOrderReportQuery, а не от конкретного ClickHouseClient.
 */
@Service
public class OrderReportQueryService {

    private final CompletedOrderReportQuery query;

    public OrderReportQueryService(CompletedOrderReportQuery query) {
        this.query = query;
    }

    public CompletedOrderReportQuery.ReportRow getCompletedReport(LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            throw new IllegalArgumentException("Параметры from/to обязательны");
        }
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("Дата 'from' не может быть позже 'to'");
        }
        try {
            return query.queryReport(from, to);
        } catch (Exception e) {
            throw new IllegalStateException("Не удалось получить отчёт: " + e.getMessage(), e);
        }
    }
}