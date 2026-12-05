package com.example.ddd.orders;

import com.example.ddd.outbox.OutboxEvent;
import com.example.ddd.outbox.OutboxEventRepository;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.core.JacksonException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class OrderService {

    private final CustomerOrderRepository repo;
    private final OutboxEventRepository outboxRepo;
    private final JsonMapper jsonMapper;

    public OrderService(CustomerOrderRepository repo,
                        OutboxEventRepository outboxRepo,
                        JsonMapper jsonMapper) {
        this.repo = repo;
        this.outboxRepo = outboxRepo;
        this.jsonMapper = jsonMapper;
    }

    public List<CustomerOrder> findAll() {
        return repo.findAll();
    }

    public CustomerOrder findById(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Заказ не найден: " + id));
    }

    @Transactional
    public CustomerOrder createDraft() {
        CustomerOrder order = new CustomerOrder();
        order.setStatus("DRAFT");
        return repo.save(order);
    }

    @Transactional
    public void addItem(Long orderId, String name, BigDecimal price) {
        CustomerOrder order = findById(orderId);
        if (!"DRAFT".equals(order.getStatus())) {
            throw new IllegalStateException("Состав можно менять только в черновике");
        }
        if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException("Цена должна быть положительной");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalStateException("Название позиции не может быть пустым");
        }
        OrderItem item = new OrderItem();
        item.setName(name);
        item.setPrice(price);
        order.addItem(item);
        repo.save(order);
    }

    @Transactional
    public void removeItem(Long orderId, Long itemId) {
        CustomerOrder order = findById(orderId);
        if (!"DRAFT".equals(order.getStatus())) {
            throw new IllegalStateException("Состав можно менять только в черновике");
        }
        order.getItems().removeIf(i -> i.getId().equals(itemId));
        order.recalculateTotal();
        repo.save(order);
    }

    @Transactional
    public void sendToKitchen(Long orderId) {
        CustomerOrder order = findById(orderId);
        if (!"DRAFT".equals(order.getStatus())) {
            throw new IllegalStateException("На кухню можно отправить только черновик");
        }
        if (order.getItems().isEmpty()) {
            throw new IllegalStateException("Нельзя отправить пустой заказ");
        }
        order.setStatus("PLACED");
        repo.save(order);
    }

    @Transactional
    public void markItemReady(Long orderId, Long itemId) {
        CustomerOrder order = findById(orderId);
        if (!"PLACED".equals(order.getStatus()) && !"PREPARING".equals(order.getStatus())) {
            throw new IllegalStateException("Отмечать готовность можно только после отправки на кухню");
        }
        OrderItem item = order.getItems().stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Позиция не найдена: " + itemId));
        item.setReady(true);

        order.setStatus(order.allItemsReady() ? "READY" : "PREPARING");
        repo.save(order);
    }

    @Transactional
    public void completeOrder(Long orderId) {
        CustomerOrder order = findById(orderId);
        if (!"READY".equals(order.getStatus())) {
            throw new IllegalStateException("Выдать можно только полностью готовый заказ");
        }
        order.setStatus("COMPLETED");
        order.setCompletedAt(LocalDateTime.now());
        repo.save(order);

        BigDecimal total = order.getTotalSum() == null
                ? BigDecimal.ZERO
                : order.getTotalSum();
        try {
            OutboxEvent event = new OutboxEvent();
            event.setAggregateId(order.getId().toString());
            event.setEventType("CustomerOrderCompleted");
            event.setPayload(jsonMapper.writeValueAsString(Map.of(
                    "orderId", order.getId(),
                    "completedAt", order.getCompletedAt().toString(),
                    "totalSum", total
            )));
            outboxRepo.save(event);
        } catch (JacksonException e) {
            throw new IllegalStateException("Не удалось сохранить событие выдачи", e);
        }
    }

    @Transactional
    public void cancelOrder(Long orderId) {
        CustomerOrder order = findById(orderId);
        if (!"DRAFT".equals(order.getStatus()) && !"PLACED".equals(order.getStatus())) {
            throw new IllegalStateException("Отмена после начала приготовления запрещена");
        }
        order.setStatus("CANCELLED");
        repo.save(order);
    }
}