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
    private final String source;   // "consume" или "adjustStock"

    public CriticalStockLevelReached(String product, BigDecimal currentQuantity,
                                     BigDecimal threshold, String source) {
        this.product = product;
        this.currentQuantity = currentQuantity;
        this.threshold = threshold;
        this.source = source;
    }

    public String getProduct() { return product; }
    public BigDecimal getCurrentQuantity() { return currentQuantity; }
    public BigDecimal getThreshold() { return threshold; }
    public String getSource() { return source; }
}