package com.samjoshuajs.expensetracker.dto;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

/**
 * Everything the app knows about one month.
 *
 * @param net             income minus expenses; negative means overspending
 * @param transactionCount how many transactions fall in the month
 * @param spendingByCategory expenses only, biggest first
 * @param budgetVsActual  every budget set for the month with actual spending
 */
public record MonthlyReportResponse(
        YearMonth month,
        BigDecimal totalIncome,
        BigDecimal totalExpenses,
        BigDecimal net,
        long transactionCount,
        List<CategoryTotalResponse> spendingByCategory,
        List<BudgetStatusResponse> budgetVsActual) {
}
