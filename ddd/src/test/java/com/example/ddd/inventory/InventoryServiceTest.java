package com.example.ddd.inventory;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.junit.jupiter.api.BeforeEach;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@Transactional
class InventoryServiceTest {

    @Autowired InventoryService service;
    @Autowired StockBatchRepository repo;

    @Autowired
    EntityManager entityManager;


    @BeforeEach
    void clean() {
        repo.deleteAll();
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void consume_takesFromNearestExpiryFirst() {
        service.receive("Картошка", new BigDecimal("3"), LocalDate.now().plusDays(5));
        service.receive("Картошка", new BigDecimal("4"), LocalDate.now().plusDays(10));

        service.consume("Картошка", new BigDecimal("5"));

        entityManager.flush();
        entityManager.clear();   // сбрасываем кэш первого уровня

        var batches = repo.findByProductOrderByExpiryDateAsc("Картошка");
        assertThat(batches.get(0).getQuantity()).isEqualByComparingTo("0");
        assertThat(batches.get(1).getQuantity()).isEqualByComparingTo("2");
    }

    @Test
    void consume_moreThanStock_throwsAndChangesNothing() {
        service.receive("Картошка", new BigDecimal("3"), LocalDate.now().plusDays(5));
        service.receive("Картошка", new BigDecimal("4"), LocalDate.now().plusDays(10));

        assertThatThrownBy(() -> service.consume("Картошка", new BigDecimal("10")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Недостаточно запаса");

        entityManager.flush();
        entityManager.clear();

        var batches = repo.findByProductOrderByExpiryDateAsc("Картошка");
        assertThat(batches.get(0).getQuantity()).isEqualByComparingTo("3");
        assertThat(batches.get(1).getQuantity()).isEqualByComparingTo("4");
    }

    @Test
    void expiredBatches_areExcluded() {
        service.receive("Картошка", new BigDecimal("5"), LocalDate.now().minusDays(1)); // просрочена
        service.receive("Картошка", new BigDecimal("2"), LocalDate.now().plusDays(5));

        assertThatThrownBy(() -> service.consume("Картошка", new BigDecimal("5")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Недостаточно запаса");
    }

    @Test
    void consume_nonPositive_throws() {
        service.receive("Картошка", new BigDecimal("5"), LocalDate.now().plusDays(5));

        assertThatThrownBy(() -> service.consume("Картошка", BigDecimal.ZERO))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void expiryToday_isStillUsable() {
        service.receive("Картошка", new BigDecimal("5"), LocalDate.now());

        service.consume("Картошка", new BigDecimal("3"));

        entityManager.flush();
        entityManager.clear();

        assertThat(repo.findByProductOrderByExpiryDateAsc("Картошка").get(0).getQuantity())
                .isEqualByComparingTo("2");
    }

    @Test
    void writeOffExpired_zerosOutExpiredBatches() {
        service.receive("Йогурт", new BigDecimal("5"), LocalDate.now().minusDays(1)); // просрочен
        service.receive("Молоко", new BigDecimal("3"), LocalDate.now().plusDays(5)); // годен

        service.writeOffExpired();
        entityManager.flush();
        entityManager.clear();

        var batches = repo.findAll();
        assertThat(batches).anyMatch(b -> b.getProduct().equals("Йогурт") && b.getQuantity().compareTo(BigDecimal.ZERO) == 0);
        assertThat(batches).anyMatch(b -> b.getProduct().equals("Молоко") && b.getQuantity().compareTo(new BigDecimal("3")) == 0);
    }

    @Test
    void adjustStock_updatesQuantity() {
        service.receive("Мука", new BigDecimal("10"), LocalDate.now().plusDays(10));
        Long batchId = repo.findAll().get(0).getId();

        service.adjustStock(batchId, new BigDecimal("8"));
        entityManager.flush();
        entityManager.clear();

        assertThat(repo.findById(batchId).get().getQuantity()).isEqualByComparingTo("8");
    }

    @Test
    void adjustStock_negativeQty_throws() {
        service.receive("Мука", new BigDecimal("10"), LocalDate.now().plusDays(10));
        Long batchId = repo.findAll().get(0).getId();

        assertThatThrownBy(() -> service.adjustStock(batchId, new BigDecimal("-1")))
                .isInstanceOf(IllegalStateException.class);
    }

}