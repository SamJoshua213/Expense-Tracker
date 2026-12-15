package com.samjoshuajs.expensetracker.controller;

import com.samjoshuajs.expensetracker.dto.MonthlyReportResponse;
import com.samjoshuajs.expensetracker.service.ReportService;
import com.samjoshuajs.expensetracker.util.MonthParser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * HTTP layer for the monthly report.
 */
@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService service;

    public ReportController(ReportService service) {
        this.service = service;
    }

    /** Totals, per-category spending and budget against actual for one month. Defaults to the current month. */
    @GetMapping("/monthly")
    public MonthlyReportResponse monthly(@RequestParam(required = false) String month) {
        return service.monthly(MonthParser.parseOrCurrent(month));
    }
}
