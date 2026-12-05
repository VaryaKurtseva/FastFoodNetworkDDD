package com.example.ddd.purchasing;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;

@Controller
@RequestMapping("/purchasing")
public class PurchasingController {

    private final PurchasingService service;

    public PurchasingController(PurchasingService service) {
        this.service = service;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("orders", service.findAll());
        return "purchasing/list";
    }

    @PostMapping("/create")
    public String create(@RequestParam String supplier, RedirectAttributes ra) {
        PurchaseOrder order = service.createDraft(supplier);
        return "redirect:/purchasing/" + order.getId();
    }

    @GetMapping("/{id}")
    public String view(@PathVariable Long id, Model model) {
        model.addAttribute("order", service.findById(id));
        return "purchasing/view";
    }

    @PostMapping("/{id}/lines")
    public String addLine(@PathVariable Long id,
                          @RequestParam String product,
                          @RequestParam BigDecimal quantity,
                          @RequestParam LocalDate expiryDate,
                          RedirectAttributes ra) {
        try {
            service.addLine(id, product, quantity, expiryDate);
        } catch (RuntimeException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/purchasing/" + id;
    }

    @PostMapping("/{id}/lines/{lineId}/remove")
    public String removeLine(@PathVariable Long id, @PathVariable Long lineId, RedirectAttributes ra) {
        try {
            service.removeLine(id, lineId);
        } catch (RuntimeException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/purchasing/" + id;
    }

    @PostMapping("/{id}/send")
    public String send(@PathVariable Long id, RedirectAttributes ra) {
        return action(id, ra, () -> service.send(id));
    }

    @PostMapping("/{id}/supplier-accept")
    public String supplierAccept(@PathVariable Long id, RedirectAttributes ra) {
        return action(id, ra, () -> service.supplierAccept(id));
    }

    @PostMapping("/{id}/supplier-reject")
    public String supplierReject(@PathVariable Long id, RedirectAttributes ra) {
        return action(id, ra, () -> service.supplierReject(id));
    }

    @PostMapping("/{id}/ship")
    public String ship(@PathVariable Long id, RedirectAttributes ra) {
        return action(id, ra, () -> service.ship(id));
    }

    @PostMapping("/{id}/arrive")
    public String arrive(@PathVariable Long id, RedirectAttributes ra) {
        return action(id, ra, () -> service.arrive(id));
    }

    @PostMapping("/{id}/check")
    public String check(@PathVariable Long id, RedirectAttributes ra) {
        return action(id, ra, () -> service.check(id));
    }

    @PostMapping("/{id}/accept")
    public String accept(@PathVariable Long id, RedirectAttributes ra) {
        return action(id, ra, () -> service.acceptAll(id));
    }

    @PostMapping("/{id}/reject")
    public String reject(@PathVariable Long id, RedirectAttributes ra) {
        return action(id, ra, () -> service.rejectAll(id));
    }

    private String action(Long id, RedirectAttributes ra, Runnable r) {
        try {
            r.run();
        } catch (RuntimeException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/purchasing/" + id;
    }
}