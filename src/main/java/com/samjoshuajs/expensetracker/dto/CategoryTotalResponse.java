package com.samjoshuajs.expensetracker.dto;

import java.math.BigDecimal;

/** One row of the per-category spending breakdown. */
public record CategoryTotalResponse(String category, BigDecimal total) {
}
