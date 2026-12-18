package com.example.ddd.outbox;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class OutboxClaimTest {

    @Autowired OutboxEventRepository repo;

    @Test
    void claim_isAtomic_andSecondClaimReturnsZero() {
        OutboxEvent e = new OutboxEvent();
        e.setAggregateId("1");
        e.setEventType("CustomerOrderCompleted");
        e.setPayload("{}");
        repo.save(e);

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime stale = now.minusMinutes(5);

        int first = repo.claim(e.getId(), now, stale);
        int second = repo.claim(e.getId(), now, stale);

        assertThat(first).isEqualTo(1);
        assertThat(second).isEqualTo(0); // уже захвачено — второй Relay не возьмёт
    }
}