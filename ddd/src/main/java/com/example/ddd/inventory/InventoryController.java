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

    public InventoryController(InventoryService service) {
        this.service = service;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("batches", service.findAll());
        return "inventory/list";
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
}
