package com.samjoshuajs.expensetracker.dto;

import com.samjoshuajs.expensetracker.domain.Budget;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;

/** A budget on its own, without spending figures. */
public record BudgetResponse(
        Long id,
        String category,
        YearMonth month,
        BigDecimal limit,
        Instant createdAt,
        Instant updatedAt) {

    public static BudgetResponse from(Budget budget) {
        return new BudgetResponse(
                budget.getId(),
                budget.getCategory(),
                budget.getMonth(),
                budget.getLimit(),
                budget.getCreatedAt(),
                budget.getUpdatedAt());
    }
}
