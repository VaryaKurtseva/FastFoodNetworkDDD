package com.example.ddd.outbox;

import com.example.ddd.analytics.ClickHouseClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class OutboxRelay {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);

    /** Событие считается «зависшим», если захвачено более 5 минут назад. */
    private static final long STALE_MINUTES = 5;

    private final OutboxEventRepository outboxRepo;
    private final ClickHouseClient clickHouse;

    public OutboxRelay(OutboxEventRepository outboxRepo, ClickHouseClient clickHouse) {
        this.outboxRepo = outboxRepo;
        this.clickHouse = clickHouse;
    }

    @Scheduled(fixedDelay = 3000)
    @Transactional
    public void pollAndPublish() {
        List<OutboxEvent> pending = outboxRepo.findByProcessedFalseOrderByIdAsc();
        for (OutboxEvent event : pending) {
            try {
                // 1. Атомарно захватываем событие (защита от гонки между Relay-ями)
                LocalDateTime now = LocalDateTime.now();
                LocalDateTime staleBefore = now.minusMinutes(STALE_MINUTES);
                int claimed = outboxRepo.claim(event.getId(), now, staleBefore);
                if (claimed == 0) {
                    continue; // уже обработано или захвачено другим Relay-ем
                }

                // 2. Доставляем (идемпотентно — см. ClickHouseClient)
                if ("CustomerOrderCompleted".equals(event.getEventType())) {
                    clickHouse.insertCompletedOrder(event.getPayload());
                }

                // 3. Помечаем обработанным
                outboxRepo.markProcessed(event.getId(), LocalDateTime.now());
            } catch (Exception e) {
                log.warn("Не удалось доставить событие {}: {}", event.getId(), e.getMessage());
                // processingStartedAt остаётся — через STALE_MINUTES событие будет
                // захвачено повторно (гарантия at-least-once + идемпотентность приёмника)
            }
        }
    }


}