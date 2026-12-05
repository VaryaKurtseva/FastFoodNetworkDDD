package com.example.ddd.outbox;

import com.example.ddd.orders.CustomerOrder;
import com.example.ddd.orders.OrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class OutboxTest {

    @Autowired OrderService orderService;
    @Autowired OutboxEventRepository outboxRepo;

    @Test
    void completeOrder_writesOutboxEventInSameTransaction() {
        CustomerOrder order = orderService.createDraft();
        orderService.addItem(order.getId(), "Бургер", new BigDecimal("250"));
        orderService.sendToKitchen(order.getId());
        Long itemId = orderService.findById(order.getId()).getItems().get(0).getId();
        orderService.markItemReady(order.getId(), itemId);

        long before = outboxRepo.count();
        orderService.completeOrder(order.getId());

        assertThat(outboxRepo.count()).isEqualTo(before + 1);

        // Ищем событие ИМЕННО для этого заказа
        OutboxEvent event = outboxRepo.findAll().stream()
                .filter(e -> e.getEventType().equals("CustomerOrderCompleted"))
                .filter(e -> e.getAggregateId().equals(order.getId().toString()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Событие для заказа не найдено"));

        assertThat(event.getAggregateId()).isEqualTo(order.getId().toString());
        assertThat(event.isProcessed()).isFalse();
        assertThat(event.getPayload()).contains("orderId").contains("totalSum");
    }

    @Test
    void outboxEvent_isNotWritten_whenCompleteFails() {
        CustomerOrder order = orderService.createDraft();
        orderService.addItem(order.getId(), "Бургер", new BigDecimal("250"));
        orderService.sendToKitchen(order.getId());
        // не отмечаем готовность — completeOrder упадёт

        long before = outboxRepo.count();
        try { orderService.completeOrder(order.getId()); } catch (Exception ignored) {}

        assertThat(outboxRepo.count()).isEqualTo(before); // события нет — атомарность
    }
}