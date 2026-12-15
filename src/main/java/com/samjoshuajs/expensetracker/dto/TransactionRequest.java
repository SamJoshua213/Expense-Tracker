package com.samjoshuajs.expensetracker.dto;

import com.samjoshuajs.expensetracker.domain.TransactionType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Payload for creating or replacing a transaction.
 *
 * @param amount   positive amount, at most two decimal places
 * @param type     INCOME or EXPENSE
 * @param category spending category, for example Food or Rent
 * @param date     the day the money moved, cannot be in the future
 * @param note     optional free text
 */
public record TransactionRequest(

        @NotNull(message = "amount is required")
        @DecimalMin(value = "0.01", message = "amount must be greater than zero")
        @Digits(integer = 12, fraction = 2, message = "amount must have at most 2 decimal places")
        BigDecimal amount,

        @NotNull(message = "type is required")
        TransactionType type,

        @NotBlank(message = "category is required")
        @Size(max = 40, message = "category must be at most 40 characters")
        String category,

        @NotNull(message = "date is required")
        @PastOrPresent(message = "date cannot be in the future")
        LocalDate date,

        @Size(max = 500, message = "note must be at most 500 characters")
        String note) {
}
