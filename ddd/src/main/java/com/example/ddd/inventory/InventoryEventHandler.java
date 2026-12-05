package com.example.ddd.inventory;

import com.example.ddd.events.ProductsAccepted;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class InventoryEventHandler {

    private final InventoryService inventoryService;

    public InventoryEventHandler(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @EventListener
    @Transactional
    public void onProductsAccepted(ProductsAccepted event) {
        for (ProductsAccepted.Item item : event.getItems()) {
            inventoryService.receive(item.getProduct(), item.getQuantity(), item.getExpiryDate());
        }
    }
}