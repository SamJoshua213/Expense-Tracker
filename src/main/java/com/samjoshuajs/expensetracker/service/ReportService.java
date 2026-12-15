package com.samjoshuajs.expensetracker.service;

import com.samjoshuajs.expensetracker.domain.TransactionType;
import com.samjoshuajs.expensetracker.dto.BudgetStatusResponse;
import com.samjoshuajs.expensetracker.dto.CategoryTotalResponse;
import com.samjoshuajs.expensetracker.dto.MonthlyReportResponse;
import com.samjoshuajs.expensetracker.repository.TransactionRepository;
import com.samjoshuajs.expensetracker.util.Money;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * Builds the monthly report: totals, the per-category spending breakdown and
 * budget against actual for every budget set that month.
 */
@Service
@Transactional(readOnly = true)
public class ReportService {

    private final TransactionRepository transactionRepository;
    private final BudgetService budgetService;

    public ReportService(TransactionRepository transactionRepository, BudgetService budgetService) {
        this.transactionRepository = transactionRepository;
        this.budgetService = budgetService;
    }

    public MonthlyReportResponse monthly(YearMonth month) {
        LocalDate from = month.atDay(1);
        LocalDate to = month.atEndOfMonth();

        BigDecimal income = Money.scale(
                transactionRepository.sumByTypeBetween(TransactionType.INCOME, from, to));
        BigDecimal expenses = Money.scale(
                transactionRepository.sumByTypeBetween(TransactionType.EXPENSE, from, to));
        BigDecimal net = Money.scale(income.subtract(expenses));
        long count = transactionRepository.countByDateBetween(from, to);

        List<CategoryTotalResponse> byCategory = transactionRepository
                .sumByCategoryBetween(TransactionType.EXPENSE, from, to).stream()
                .map(row -> new CategoryTotalResponse(row.getCategory(), Money.scale(row.getTotal())))
                .toList();

        List<BudgetStatusResponse> budgetVsActual = budgetService.statusForMonth(month);

        return new MonthlyReportResponse(month, income, expenses, net, count, byCategory, budgetVsActual);
    }
}
