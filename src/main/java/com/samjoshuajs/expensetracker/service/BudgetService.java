package com.samjoshuajs.expensetracker.service;

import com.samjoshuajs.expensetracker.domain.Budget;
import com.samjoshuajs.expensetracker.domain.TransactionType;
import com.samjoshuajs.expensetracker.dto.BudgetRequest;
import com.samjoshuajs.expensetracker.dto.BudgetResponse;
import com.samjoshuajs.expensetracker.dto.BudgetStatusResponse;
import com.samjoshuajs.expensetracker.exception.DuplicateResourceException;
import com.samjoshuajs.expensetracker.exception.ResourceNotFoundException;
import com.samjoshuajs.expensetracker.repository.BudgetRepository;
import com.samjoshuajs.expensetracker.repository.TransactionRepository;
import com.samjoshuajs.expensetracker.util.Money;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Business rules for monthly budgets, including the budget against actual
 * spending comparison that the reports and the budget list both use.
 */
@Service
@Transactional
public class BudgetService {

    private final BudgetRepository budgetRepository;
    private final TransactionRepository transactionRepository;

    public BudgetService(BudgetRepository budgetRepository, TransactionRepository transactionRepository) {
        this.budgetRepository = budgetRepository;
        this.transactionRepository = transactionRepository;
    }

    public BudgetResponse create(BudgetRequest request) {
        String category = TransactionService.normalizeCategory(request.category());
        if (budgetRepository.existsByCategoryIgnoreCaseAndMonth(category, request.month())) {
            throw duplicate(category, request.month());
        }
        Budget budget = new Budget(category, request.month(), Money.scale(request.limit()));
        return BudgetResponse.from(budgetRepository.save(budget));
    }

    @Transactional(readOnly = true)
    public BudgetResponse get(Long id) {
        return BudgetResponse.from(find(id));
    }

    @Transactional(readOnly = true)
    public List<BudgetStatusResponse> statusForMonth(YearMonth month) {
        List<Budget> budgets = budgetRepository.findByMonthOrderByCategoryAsc(month);
        if (budgets.isEmpty()) {
            return List.of();
        }
        Map<String, BigDecimal> spentByCategory = spentByCategory(month);
        return budgets.stream()
                .map(budget -> status(budget, spentByCategory))
                .toList();
    }

    public BudgetResponse update(Long id, BudgetRequest request) {
        Budget budget = find(id);
        String category = TransactionService.normalizeCategory(request.category());
        boolean moved = !budget.getCategory().equalsIgnoreCase(category) || !budget.getMonth().equals(request.month());
        if (moved && budgetRepository.existsByCategoryIgnoreCaseAndMonth(category, request.month())) {
            throw duplicate(category, request.month());
        }
        budget.updateFrom(category, request.month(), Money.scale(request.limit()));
        return BudgetResponse.from(budgetRepository.save(budget));
    }

    public void delete(Long id) {
        budgetRepository.delete(find(id));
    }

    /** What has been spent per category in a month, keyed by lower case category. */
    private Map<String, BigDecimal> spentByCategory(YearMonth month) {
        LocalDate from = month.atDay(1);
        LocalDate to = month.atEndOfMonth();
        Map<String, BigDecimal> spent = new HashMap<>();
        for (TransactionRepository.CategoryTotal row
                : transactionRepository.sumByCategoryBetween(TransactionType.EXPENSE, from, to)) {
            spent.put(row.getCategory().toLowerCase(Locale.ROOT), Money.zeroIfNull(row.getTotal()));
        }
        return spent;
    }

    private BudgetStatusResponse status(Budget budget, Map<String, BigDecimal> spentByCategory) {
        BigDecimal spent = spentByCategory.getOrDefault(budget.getCategory().toLowerCase(Locale.ROOT), BigDecimal.ZERO);
        BigDecimal limit = Money.scale(budget.getLimit());
        BigDecimal remaining = limit.subtract(spent);
        boolean overBudget = remaining.signum() < 0;
        BigDecimal overBy = overBudget ? spent.subtract(limit) : BigDecimal.ZERO;
        return new BudgetStatusResponse(
                budget.getId(),
                budget.getCategory(),
                budget.getMonth(),
                limit,
                Money.scale(spent),
                Money.scale(remaining),
                overBudget,
                Money.scale(overBy));
    }

    private Budget find(Long id) {
        return budgetRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.forBudget(id));
    }

    private DuplicateResourceException duplicate(String category, YearMonth month) {
        return new DuplicateResourceException(
                "A budget for " + category + " in " + month + " already exists");
    }
}
