package com.samjoshuajs.expensetracker.util;

import com.samjoshuajs.expensetracker.exception.BadRequestException;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;

/**
 * Reads the {@code month} query parameter. A missing value means the current
 * month, and anything unparseable is a 400 rather than a 500.
 */
public final class MonthParser {

    private MonthParser() {
    }

    public static YearMonth parseOrCurrent(String month) {
        if (month == null || month.isBlank()) {
            return YearMonth.now();
        }
        try {
            return YearMonth.parse(month.trim());
        } catch (DateTimeParseException ex) {
            throw new BadRequestException("'month' must use the format yyyy-MM, for example 2026-12");
        }
    }
}
