package com.example.ddd.events;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Факт: продукция по заказу поставщику принята и подлежит оприходованию.
 * Публикуется Purchasing, потребляется Inventory.
 */
public class ProductsAccepted {

    private final Long purchaseOrderId;
    private final List<Item> items;

    public ProductsAccepted(Long purchaseOrderId, List<Item> items) {
        this.purchaseOrderId = purchaseOrderId;
        this.items = List.copyOf(items);
    }

    public Long getPurchaseOrderId() { return purchaseOrderId; }
    public List<Item> getItems() { return items; }

    /** Одна принятая строка: продукт, количество (кг), срок годности. */
    public static class Item {
        private final String product;
        private final BigDecimal quantity;
        private final LocalDate expiryDate;

        public Item(String product, BigDecimal quantity, LocalDate expiryDate) {
            this.product = product;
            this.quantity = quantity;
            this.expiryDate = expiryDate;
        }

        public String getProduct() { return product; }
        public BigDecimal getQuantity() { return quantity; }
        public LocalDate getExpiryDate() { return expiryDate; }
    }
}