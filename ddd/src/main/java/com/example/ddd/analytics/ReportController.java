package com.example.ddd.analytics;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;

@Controller
@RequestMapping("/reports")
public class ReportController {

    private final OrderReportQueryService queryService;

    public ReportController(OrderReportQueryService queryService) {
        this.queryService = queryService;
    }

    @GetMapping("/completed")
    public String completed(@RequestParam(required = false)
                            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                            @RequestParam(required = false)
                            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                            Model model) {
        LocalDate today = LocalDate.now();
        if (from == null) from = today.minusDays(7);
        if (to == null) to = today;

        if (from.isAfter(to)) {
            model.addAttribute("error", "Дата 'С' не может быть позже даты 'По'");
        } else {
            try {
                // Тип возвращаемого значения — CompletedOrderReportQuery.ReportRow.
                // В шаблоне используются поля count и totalSum — они совпадают.
                CompletedOrderReportQuery.ReportRow row =
                        queryService.getCompletedReport(from, to);
                model.addAttribute("row", row);
            } catch (RuntimeException e) {
                model.addAttribute("error", e.getMessage());
            }
        }

        model.addAttribute("from", from);
        model.addAttribute("to", to);
        return "reports/completed";
    }
}