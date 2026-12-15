package com.samjoshuajs.expensetracker.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.YearMonth;

/**
 * Payload for creating or replacing a monthly budget.
 *
 * @param category the category the budget covers
 * @param month    the month, written as yyyy-MM, for example 2026-12
 * @param limit    the spending limit for that category in that month
 */
public record BudgetRequest(

        @NotBlank(message = "category is required")
        @Size(max = 40, message = "category must be at most 40 characters")
        String category,

        @NotNull(message = "month is required")
        YearMonth month,

        @NotNull(message = "limit is required")
        @DecimalMin(value = "0.01", message = "limit must be greater than zero")
        @Digits(integer = 12, fraction = 2, message = "limit must have at most 2 decimal places")
        BigDecimal limit) {
}
