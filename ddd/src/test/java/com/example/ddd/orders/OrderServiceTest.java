package com.example.ddd.orders;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@Transactional
class OrderServiceTest {

    @Autowired OrderService service;

    @Test
    void cannotAddItem_whenNotDraft() {
        CustomerOrder order = service.createDraft();
        service.addItem(order.getId(), "Бургер", new BigDecimal("250"));
        service.sendToKitchen(order.getId());

        assertThatThrownBy(() -> service.addItem(order.getId(), "Кола", new BigDecimal("100")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("только в черновике");
    }

    @Test
    void cannotSendEmptyOrder() {
        CustomerOrder order = service.createDraft();

        assertThatThrownBy(() -> service.sendToKitchen(order.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("пустой заказ");
    }

    @Test
    void firstItemReady_doesNotMakeOrderReady() {
        CustomerOrder order = service.createDraft();
        service.addItem(order.getId(), "Бургер", new BigDecimal("250"));
        service.addItem(order.getId(), "Кола", new BigDecimal("100"));
        service.sendToKitchen(order.getId());

        Long firstItemId = service.findById(order.getId()).getItems().get(0).getId();
        service.markItemReady(order.getId(), firstItemId);

        assertThat(service.findById(order.getId()).getStatus()).isEqualTo("PREPARING");
    }

    @Test
    void allItemsReady_makesOrderReady() {
        CustomerOrder order = service.createDraft();
        service.addItem(order.getId(), "Бургер", new BigDecimal("250"));
        service.addItem(order.getId(), "Кола", new BigDecimal("100"));
        service.sendToKitchen(order.getId());

        var items = service.findById(order.getId()).getItems();
        service.markItemReady(order.getId(), items.get(0).getId());
        service.markItemReady(order.getId(), items.get(1).getId());

        assertThat(service.findById(order.getId()).getStatus()).isEqualTo("READY");
    }

    @Test
    void cannotComplete_whenNotReady() {
        CustomerOrder order = service.createDraft();
        service.addItem(order.getId(), "Бургер", new BigDecimal("250"));
        service.sendToKitchen(order.getId());

        assertThatThrownBy(() -> service.completeOrder(order.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("готовый заказ");
    }

    @Test
    void cannotCancel_whenPreparing() {
        CustomerOrder order = service.createDraft();
        service.addItem(order.getId(), "Бургер", new BigDecimal("250"));
        service.sendToKitchen(order.getId());

        Long itemId = service.findById(order.getId()).getItems().get(0).getId();
        service.markItemReady(order.getId(), itemId); // → PREPARING

        assertThatThrownBy(() -> service.cancelOrder(order.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Отмена после начала приготовления запрещена");
    }

    @Test
    void canCancel_whenPlaced() {
        CustomerOrder order = service.createDraft();
        service.addItem(order.getId(), "Бургер", new BigDecimal("250"));
        service.sendToKitchen(order.getId());

        service.cancelOrder(order.getId());

        assertThat(service.findById(order.getId()).getStatus()).isEqualTo("CANCELLED");
    }

    @Test
    void removeItem_recalculatesTotal() {
        CustomerOrder order = service.createDraft();
        service.addItem(order.getId(), "Бургер", new BigDecimal("250"));
        service.addItem(order.getId(), "Кола", new BigDecimal("100"));
        assertThat(service.findById(order.getId()).getTotalSum())
                .isEqualByComparingTo("350");

        Long firstItemId = service.findById(order.getId()).getItems().get(0).getId();
        service.removeItem(order.getId(), firstItemId);

        assertThat(service.findById(order.getId()).getTotalSum())
                .isEqualByComparingTo("100");
    }
}