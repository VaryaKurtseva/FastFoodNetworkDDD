package com.example.ddd.inventory;

import com.example.ddd.events.CriticalStockLevelReached;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class InventoryNotificationService {

    private final List<String> notifications = new CopyOnWriteArrayList<>();

    @EventListener
    public void onCriticalStock(CriticalStockLevelReached event) {
        String reason = "adjustStock".equals(event.getSource())
                ? "после инвентаризации"
                : "после списания";
        String msg = String.format(
                "ВНИМАНИЕ (%s): Критический запас '%s' (осталось %s кг, порог %s кг). Требуется решение по пополнению!",
                reason, event.getProduct(), event.getCurrentQuantity(), event.getThreshold());
        notifications.add(msg);
        System.out.println(msg);
    }

    public List<String> getNotifications() {
        return List.copyOf(notifications);
    }

    public void clear() {
        notifications.clear();
    }
}