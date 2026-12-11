package com.example.ddd.inventory;

import com.example.ddd.events.CriticalStockLevelReached;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class InventoryNotificationService {
    private final List<String> notifications = new ArrayList<>();

    @EventListener
    public void onCriticalStock(CriticalStockLevelReached event) {
        String msg = String.format("ВНИМАНИЕ: Критический запас '%s' (осталось %s кг, порог %s кг). Требуется закупка!",
                event.getProduct(), event.getCurrentQuantity(), event.getThreshold());
        notifications.add(msg);
        System.out.println(msg); // Дублируем в консоль
    }

    public List<String> getNotifications() {
        return notifications;
    }

    public void clear() {
        notifications.clear();
    }
}