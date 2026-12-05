package com.example.ddd.analytics;

import com.example.ddd.orders.CustomerOrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.lang.reflect.Field;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class CqrsSeparationTest {

    @Autowired OrderReportQueryService queryService;

    @Test
    void queryService_mustNotDependOnPostgresRepository() {
        // Query-сервис не должен иметь поле CustomerOrderRepository
        boolean hasPostgresRepo = false;
        for (Field f : OrderReportQueryService.class.getDeclaredFields()) {
            if (CustomerOrderRepository.class.isAssignableFrom(f.getType())) {
                hasPostgresRepo = true;
            }
        }
        assertThat(hasPostgresRepo)
                .as("Query-сервис не должен зависеть от операционной БД (CQRS)")
                .isFalse();
    }
}