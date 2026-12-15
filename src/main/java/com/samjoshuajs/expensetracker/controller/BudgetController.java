package com.samjoshuajs.expensetracker.controller;

import com.samjoshuajs.expensetracker.dto.BudgetRequest;
import com.samjoshuajs.expensetracker.dto.BudgetResponse;
import com.samjoshuajs.expensetracker.dto.BudgetStatusResponse;
import com.samjoshuajs.expensetracker.service.BudgetService;
import com.samjoshuajs.expensetracker.util.MonthParser;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.YearMonth;
import java.util.List;

/**
 * HTTP layer for monthly budgets.
 */
@RestController
@RequestMapping("/api/budgets")
public class BudgetController {

    private final BudgetService service;

    public BudgetController(BudgetService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<BudgetResponse> create(@Valid @RequestBody BudgetRequest request) {
        BudgetResponse created = service.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    /** Budgets for a month with what has been spent against each one. Defaults to the current month. */
    @GetMapping
    public List<BudgetStatusResponse> list(@RequestParam(required = false) String month) {
        YearMonth resolved = MonthParser.parseOrCurrent(month);
        return service.statusForMonth(resolved);
    }

    @GetMapping("/{id}")
    public BudgetResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PutMapping("/{id}")
    public BudgetResponse update(@PathVariable Long id, @Valid @RequestBody BudgetRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
