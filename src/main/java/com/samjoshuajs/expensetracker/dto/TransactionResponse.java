package com.samjoshuajs.expensetracker.dto;

import com.samjoshuajs.expensetracker.domain.Transaction;
import com.samjoshuajs.expensetracker.domain.TransactionType;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** A transaction as the API returns it. */
public record TransactionResponse(
        Long id,
        BigDecimal amount,
        TransactionType type,
        String category,
        LocalDate date,
        String note,
        Instant createdAt,
        Instant updatedAt) {

    public static TransactionResponse from(Transaction transaction) {
        return new TransactionResponse(
                transaction.getId(),
                transaction.getAmount(),
                transaction.getType(),
                transaction.getCategory(),
                transaction.getDate(),
                transaction.getNote(),
                transaction.getCreatedAt(),
                transaction.getUpdatedAt());
    }
}
