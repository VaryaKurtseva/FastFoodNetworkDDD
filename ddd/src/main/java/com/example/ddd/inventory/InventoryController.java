package com.example.ddd.inventory;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;

@Controller
@RequestMapping("/inventory")
public class InventoryController {

    private final InventoryService service;
    private final InventoryNotificationService notifications;

    public InventoryController(InventoryService service, InventoryNotificationService notifications) {
        this.service = service;
        this.notifications = notifications;
    }



    @PostMapping("/receive")
    public String receive(@RequestParam String product,
                          @RequestParam BigDecimal quantity,
                          @RequestParam LocalDate expiryDate,
                          RedirectAttributes ra) {
        try {
            service.receive(product, quantity, expiryDate);
        } catch (RuntimeException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/inventory";
    }

    @PostMapping("/consume")
    public String consume(@RequestParam String product,
                          @RequestParam BigDecimal quantity,
                          RedirectAttributes ra) {
        try {
            service.consume(product, quantity);
        } catch (RuntimeException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/inventory";
    }
    @GetMapping
    public String list(Model model) {
        model.addAttribute("batches", service.findAll());
        model.addAttribute("notifications", notifications.getNotifications());
        notifications.clear(); // Показываем один раз
        return "inventory/list";
    }
    @PostMapping("/write-off-expired")
    public String writeOffExpired(RedirectAttributes ra) {
        try {
            service.writeOffExpired();
            ra.addFlashAttribute("success", "Просроченные партии успешно списаны");
        } catch (RuntimeException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/inventory";
    }

    @PostMapping("/adjust")
    public String adjustStock(@RequestParam Long batchId,
                              @RequestParam BigDecimal actualQty,
                              RedirectAttributes ra) {
        try {
            service.adjustStock(batchId, actualQty);
            ra.addFlashAttribute("success", "Инвентаризация проведена");
        } catch (RuntimeException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/inventory";
    }
}
