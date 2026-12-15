package com.samjoshuajs.expensetracker.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Keeps every amount in the API at two decimal places. */
public final class Money {

    private Money() {
    }

    public static BigDecimal zeroIfNull(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    public static BigDecimal scale(BigDecimal value) {
        return zeroIfNull(value).setScale(2, RoundingMode.HALF_UP);
    }
}
