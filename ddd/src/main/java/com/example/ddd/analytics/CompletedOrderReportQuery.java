package com.example.ddd.analytics;

import java.time.LocalDate;

/**
 * Порт Query-стороны CQRS.
 * Query-сервис зависит только от этого интерфейса, не от конкретного клиента ClickHouse.
 */
public interface CompletedOrderReportQuery {
    ReportRow queryReport(LocalDate from, LocalDate to) throws Exception;

    record ReportRow(long count, java.math.BigDecimal totalSum) {}
}