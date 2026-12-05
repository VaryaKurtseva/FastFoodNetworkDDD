package com.example.ddd.inventory;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class InventoryService {

    private final StockBatchRepository repo;

    public InventoryService(StockBatchRepository repo) {
        this.repo = repo;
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
    }
}