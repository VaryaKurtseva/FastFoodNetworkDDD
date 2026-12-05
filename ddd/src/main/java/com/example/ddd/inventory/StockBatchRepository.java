package com.example.ddd.inventory;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface StockBatchRepository extends JpaRepository<StockBatch, Long> {
    List<StockBatch> findByProductOrderByExpiryDateAsc(String product);
    List<StockBatch> findAllByOrderByProductAscExpiryDateAsc();
}