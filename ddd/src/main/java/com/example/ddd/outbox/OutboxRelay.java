package com.example.ddd.outbox;

import com.example.ddd.analytics.ClickHouseClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class OutboxRelay {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);

    private final OutboxEventRepository outboxRepo;
    private final ClickHouseClient clickHouse;

    public OutboxRelay(OutboxEventRepository outboxRepo, ClickHouseClient clickHouse) {
        this.outboxRepo = outboxRepo;
        this.clickHouse = clickHouse;
    }

    @Scheduled(fixedDelay = 3000)   // каждые 3 секунды
    public void pollAndPublish() {
        List<OutboxEvent> pending = outboxRepo.findByProcessedFalseOrderByIdAsc();
        for (OutboxEvent event : pending) {
            try {
                if ("CustomerOrderCompleted".equals(event.getEventType())) {
                    clickHouse.insertCompletedOrder(event.getPayload());
                }
                event.setProcessed(true);
                event.setProcessedAt(LocalDateTime.now());
                outboxRepo.save(event);
            } catch (Exception e) {
                // НЕ помечаем processed — повторим при следующем запуске
                log.warn("Не удалось доставить событие {}: {}", event.getId(), e.getMessage());
            }
        }
    }
}