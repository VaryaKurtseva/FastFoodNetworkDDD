package com.example.ddd.events;

import java.math.BigDecimal;

/**
 * Факт: остаток продукта на складе упал ниже критической отметки.
 * Информирует менеджера о необходимости закупки.
 */
public class CriticalStockLevelReached {
    private final String product;
    private final BigDecimal currentQuantity;
    private final BigDecimal threshold;

    public CriticalStockLevelReached(String product, BigDecimal currentQuantity, BigDecimal threshold) {
        this.product = product;
        this.currentQuantity = currentQuantity;
        this.threshold = threshold;
    }

    public String getProduct() { return product; }
    public BigDecimal getCurrentQuantity() { return currentQuantity; }
    public BigDecimal getThreshold() { return threshold; }
}