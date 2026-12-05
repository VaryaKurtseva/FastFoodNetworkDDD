package com.example.ddd.events;

import com.example.ddd.inventory.StockBatchRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class ProductsAcceptedEventTest {

    @Autowired ApplicationEventPublisher publisher;
    @Autowired StockBatchRepository batchRepo;

    @Test
    void publishingProductsAccepted_createsStockBatch() {
        long before = batchRepo.count();

        ProductsAccepted event = new ProductsAccepted(1L, List.of(
                new ProductsAccepted.Item("Картошка", new BigDecimal("10"), LocalDate.now().plusDays(10))
        ));
        publisher.publishEvent(event);

        assertThat(batchRepo.count()).isEqualTo(before + 1);
        assertThat(batchRepo.findAll())
                .anyMatch(b -> b.getProduct().equals("Картошка")
                        && b.getQuantity().compareTo(new BigDecimal("10")) == 0);
    }
}