package com.example.ddd.purchasing;


import com.example.ddd.events.ProductsAccepted;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class PurchasingService {

    private final PurchaseOrderRepository repo;
    private final ApplicationEventPublisher eventPublisher;

    public PurchasingService(PurchaseOrderRepository repo, ApplicationEventPublisher eventPublisher) {
        this.repo = repo;
        this.eventPublisher = eventPublisher;
    }

    public List<PurchaseOrder> findAll() {
        return repo.findAll();
    }

    public PurchaseOrder findById(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Заказ поставщику не найден: " + id));
    }

    @Transactional
    public PurchaseOrder createDraft(String supplier) {
        PurchaseOrder order = new PurchaseOrder();
        order.setSupplier(supplier);
        order.setStatus("DRAFT");
        return repo.save(order);
    }

    @Transactional
    public void addLine(Long orderId, String product, BigDecimal qty, LocalDate expiryDate) {
        PurchaseOrder order = findById(orderId);
        if (!"DRAFT".equals(order.getStatus())) {
            throw new IllegalStateException("Добавлять строки можно только в черновик");
        }
        if (qty.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException("Количество должно быть положительным");
        }
        PurchaseOrderLine line = new PurchaseOrderLine();
        line.setProduct(product);
        line.setQuantity(qty);
        line.setExpiryDate(expiryDate);
        order.addLine(line);
        repo.save(order);
    }

    @Transactional
    public void removeLine(Long orderId, Long lineId) {
        PurchaseOrder order = findById(orderId);
        if (!"DRAFT".equals(order.getStatus())) {
            throw new IllegalStateException("Удалять строки можно только в черновике");
        }
        order.getLines().removeIf(l -> l.getId().equals(lineId));
        repo.save(order);
    }

    @Transactional
    public void send(Long orderId) {
        PurchaseOrder order = findById(orderId);
        if (!"DRAFT".equals(order.getStatus())) {
            throw new IllegalStateException("Отправить можно только черновик");
        }
        if (order.isEmpty()) {
            throw new IllegalStateException("Нельзя отправить пустой заказ");
        }
        order.setStatus("SENT");
        repo.save(order);
    }

    @Transactional
    public void supplierAccept(Long orderId) {
        PurchaseOrder order = findById(orderId);
        if (!"SENT".equals(order.getStatus())) {
            throw new IllegalStateException("Поставщик может ответить только на отправленный заказ");
        }
        order.setStatus("ACCEPTED");
        repo.save(order);
    }

    @Transactional
    public void supplierReject(Long orderId) {
        PurchaseOrder order = findById(orderId);
        if (!"SENT".equals(order.getStatus())) {
            throw new IllegalStateException("Поставщик может отказаться только до отгрузки");
        }
        order.setStatus("REJECTED");
        repo.save(order);
    }

    @Transactional
    public void ship(Long orderId) {
        PurchaseOrder order = findById(orderId);
        if (!"ACCEPTED".equals(order.getStatus())) {
            throw new IllegalStateException("Отгрузить можно только принятый поставщиком заказ");
        }
        order.setStatus("SHIPPED");
        repo.save(order);
    }

    @Transactional
    public void arrive(Long orderId) {
        PurchaseOrder order = findById(orderId);
        if (!"SHIPPED".equals(order.getStatus())) {
            throw new IllegalStateException("Прибыть может только отгруженный заказ");
        }
        order.setStatus("ARRIVED");
        repo.save(order);
    }

    @Transactional
    public void check(Long orderId) {
        PurchaseOrder order = findById(orderId);
        if (!"ARRIVED".equals(order.getStatus())) {
            throw new IllegalStateException("Проверить можно только прибывший заказ");
        }
        order.setStatus("CHECKED");
        repo.save(order);
    }

    /**
     * Принять всю поставку: каждая строка оприходуется в Inventory.
     * Идемпотентно: если строка уже accepted, повторно не создаёт партию.
     */
    @Transactional
    public void acceptAll(Long orderId) {
        PurchaseOrder order = findById(orderId);
        if (!"CHECKED".equals(order.getStatus())) {
            throw new IllegalStateException("Принять можно только проверенную поставку");
        }

        // Собираем только ещё не обработанные строки (идемпотентность)
        List<ProductsAccepted.Item> items = new ArrayList<>();
        for (PurchaseOrderLine line : order.getLines()) {
            if (line.isAccepted()) {
                continue;
            }
            items.add(new ProductsAccepted.Item(
                    line.getProduct(),
                    line.getQuantity(),
                    line.getExpiryDate()
            ));
            line.setAccepted(true);
        }

        order.setStatus("RECEIVED");
        repo.save(order);

        // Публикуем факт — кто подписан, тот и отреагирует
        if (!items.isEmpty()) {
            eventPublisher.publishEvent(new ProductsAccepted(order.getId(), items));
        }
    }


    @Transactional
    public void rejectAll(Long orderId) {
        PurchaseOrder order = findById(orderId);
        if (!"CHECKED".equals(order.getStatus())) {
            throw new IllegalStateException("Отклонить можно только проверенную поставку");
        }
        order.setStatus("RETURNED");
        repo.save(order); // в Inventory ничего не попадает
    }
}