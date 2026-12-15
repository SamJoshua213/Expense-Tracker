package com.samjoshuajs.expensetracker.domain;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.time.LocalDate;
import java.time.YearMonth;

/**
 * Stores a {@link YearMonth} as the first day of that month, which keeps the
 * column a plain SQL date and still lets the API speak in "2026-12".
 */
@Converter(autoApply = true)
public class YearMonthConverter implements AttributeConverter<YearMonth, LocalDate> {

    @Override
    public LocalDate convertToDatabaseColumn(YearMonth attribute) {
        return attribute == null ? null : attribute.atDay(1);
    }

    @Override
    public YearMonth convertToEntityAttribute(LocalDate dbData) {
        return dbData == null ? null : YearMonth.from(dbData);
    }
}
