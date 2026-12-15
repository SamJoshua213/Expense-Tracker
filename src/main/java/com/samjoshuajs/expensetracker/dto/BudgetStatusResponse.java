package com.samjoshuajs.expensetracker.dto;

import java.math.BigDecimal;
import java.time.YearMonth;

/**
 * A budget with what has actually been spent against it.
 *
 * @param remaining limit minus spent; negative means overspent
 * @param overBudget true when spending passed the limit
 * @param overBy     how far past the limit spending went, zero when within budget
 */
public record BudgetStatusResponse(
        Long budgetId,
        String category,
        YearMonth month,
        BigDecimal limit,
        BigDecimal spent,
        BigDecimal remaining,
        boolean overBudget,
        BigDecimal overBy) {
}
