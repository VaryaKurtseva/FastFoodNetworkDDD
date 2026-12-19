package com.example.ddd.inventory;

import com.example.ddd.events.CriticalStockLevelReached;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class InventoryService {

    private final StockBatchRepository repo;
    private final ApplicationEventPublisher eventPublisher;
    private static final BigDecimal CRITICAL_THRESHOLD = new BigDecimal("5");

    public InventoryService(StockBatchRepository repo, ApplicationEventPublisher eventPublisher) {
        this.repo = repo;
        this.eventPublisher = eventPublisher;
    }

    public List<StockBatch> findAll() {
        return repo.findAllByOrderByProductAscExpiryDateAsc();
    }

    @Transactional
    public void receive(String product, BigDecimal qty, LocalDate expiryDate) {
        if (qty.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException("Количество должно быть положительным");
        }
        StockBatch batch = new StockBatch();
        batch.setProduct(product);
        batch.setQuantity(qty);
        batch.setExpiryDate(expiryDate);
        repo.save(batch);
    }


    @Transactional
    public void writeOffExpired() {
        LocalDate today = LocalDate.now();
        List<StockBatch> expired = repo.findAll().stream()
                .filter(b -> b.getExpiryDate().isBefore(today))
                .filter(b -> b.getQuantity().compareTo(BigDecimal.ZERO) > 0)
                .toList();

        for (StockBatch batch : expired) {
            batch.setQuantity(BigDecimal.ZERO); // Списываем в ноль
            repo.save(batch);
        }
    }

    @Transactional
    public void adjustStock(Long batchId, BigDecimal actualQty) {
        StockBatch batch = repo.findById(batchId)
                .orElseThrow(() -> new IllegalArgumentException("Партия не найдена"));
        if (actualQty.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalStateException("Фактическое количество не может быть отрицательным");
        }
        batch.setQuantity(actualQty);
        repo.save(batch);

        // Учитываем изменение запаса после подсчёта:
        // пересчитываем суммарный остаток по продукту (только годные партии,
        // срок годности включительно по дате ресторана) и публикуем событие,
        // если остаток ниже критического порога.
        LocalDate today = LocalDate.now();
        BigDecimal total = repo.findByProductOrderByExpiryDateAsc(batch.getProduct())
                .stream()
                .filter(b -> !b.getExpiryDate().isBefore(today))
                .map(StockBatch::getQuantity)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (total.compareTo(CRITICAL_THRESHOLD) < 0) {
            eventPublisher.publishEvent(new CriticalStockLevelReached(
                    batch.getProduct(), total, CRITICAL_THRESHOLD, "adjustStock"));
        }
    }
    @Transactional
    public void consume(String product, BigDecimal qty) {
        if (qty.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException("Расход должен быть положительным");
        }

        LocalDate today = LocalDate.now();
        List<StockBatch> batches = repo.findByProductOrderByExpiryDateAsc(product)
                .stream()
                .filter(b -> !b.getExpiryDate().isBefore(today))
                .toList();

        BigDecimal total = batches.stream()
                .map(StockBatch::getQuantity)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (total.compareTo(qty) < 0) {
            throw new IllegalStateException("Недостаточно запаса: есть " + total + ", нужно " + qty);
        }

        BigDecimal remaining = qty;
        for (StockBatch batch : batches) {
            if (remaining.compareTo(BigDecimal.ZERO) == 0) break;
            BigDecimal take = batch.getQuantity().min(remaining);
            batch.setQuantity(batch.getQuantity().subtract(take));
            remaining = remaining.subtract(take);
            repo.save(batch);
        }

        // Проверка критического запаса после списания
        BigDecimal newTotal = total.subtract(qty);
        if (newTotal.compareTo(CRITICAL_THRESHOLD) < 0) {
            eventPublisher.publishEvent(new CriticalStockLevelReached(
                    product, newTotal, CRITICAL_THRESHOLD, "consume"));
        }
    }
}