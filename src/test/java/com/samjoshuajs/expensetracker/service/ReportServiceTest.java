package com.samjoshuajs.expensetracker.service;

import com.samjoshuajs.expensetracker.domain.TransactionType;
import com.samjoshuajs.expensetracker.dto.BudgetStatusResponse;
import com.samjoshuajs.expensetracker.dto.CategoryTotalResponse;
import com.samjoshuajs.expensetracker.dto.MonthlyReportResponse;
import com.samjoshuajs.expensetracker.repository.TransactionRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * Unit tests for the monthly report: totals, net, the category breakdown and
 * the budget comparison it pulls from the budget service.
 */
@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    private static final YearMonth DEC = YearMonth.of(2026, 12);

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private BudgetService budgetService;

    @InjectMocks
    private ReportService service;

    private record CategoryRow(String category, BigDecimal total)
            implements TransactionRepository.CategoryTotal {

        @Override
        public String getCategory() {
            return category;
        }

        @Override
        public BigDecimal getTotal() {
            return total;
        }
    }

    @Test
    @DisplayName("monthly report adds up income, expenses and net")
    void monthlyReportTotals() {
        when(transactionRepository.sumByTypeBetween(TransactionType.INCOME, DEC.atDay(1), DEC.atEndOfMonth()))
                .thenReturn(new BigDecimal("5000.00"));
        when(transactionRepository.sumByTypeBetween(TransactionType.EXPENSE, DEC.atDay(1), DEC.atEndOfMonth()))
                .thenReturn(new BigDecimal("420.50"));
        when(transactionRepository.countByDateBetween(DEC.atDay(1), DEC.atEndOfMonth())).thenReturn(7L);
        when(transactionRepository.sumByCategoryBetween(TransactionType.EXPENSE, DEC.atDay(1), DEC.atEndOfMonth()))
                .thenReturn(List.of(
                        new CategoryRow("Food", new BigDecimal("300.00")),
                        new CategoryRow("Transport", new BigDecimal("120.50"))));
        when(budgetService.statusForMonth(DEC)).thenReturn(List.of(
                new BudgetStatusResponse(1L, "Food", DEC, new BigDecimal("500.00"), new BigDecimal("300.00"),
                        new BigDecimal("200.00"), false, new BigDecimal("0.00"))));

        MonthlyReportResponse report = service.monthly(DEC);

        assertThat(report.month()).isEqualTo(DEC);
        assertThat(report.totalIncome()).isEqualByComparingTo("5000.00");
        assertThat(report.totalExpenses()).isEqualByComparingTo("420.50");
        assertThat(report.net()).isEqualByComparingTo("4579.50");
        assertThat(report.transactionCount()).isEqualTo(7);
        assertThat(report.spendingByCategory()).containsExactly(
                new CategoryTotalResponse("Food", new BigDecimal("300.00")),
                new CategoryTotalResponse("Transport", new BigDecimal("120.50")));
        assertThat(report.budgetVsActual()).hasSize(1);
        assertThat(report.budgetVsActual().get(0).overBudget()).isFalse();
    }

    @Test
    @DisplayName("monthly report shows a negative net when spending beats income")
    void monthlyReportNegativeNet() {
        when(transactionRepository.sumByTypeBetween(eq(TransactionType.INCOME), any(), any()))
                .thenReturn(new BigDecimal("1000.00"));
        when(transactionRepository.sumByTypeBetween(eq(TransactionType.EXPENSE), any(), any()))
                .thenReturn(new BigDecimal("1400.00"));
        when(transactionRepository.countByDateBetween(any(), any())).thenReturn(4L);
        when(transactionRepository.sumByCategoryBetween(eq(TransactionType.EXPENSE), any(), any()))
                .thenReturn(List.of());
        when(budgetService.statusForMonth(DEC)).thenReturn(List.of());

        MonthlyReportResponse report = service.monthly(DEC);

        assertThat(report.net()).isEqualByComparingTo("-400.00");
        assertThat(report.spendingByCategory()).isEmpty();
        assertThat(report.budgetVsActual()).isEmpty();
    }

    @Test
    @DisplayName("monthly report on an empty month returns zeros, not nulls")
    void monthlyReportEmptyMonth() {
        when(transactionRepository.sumByTypeBetween(eq(TransactionType.INCOME), any(), any())).thenReturn(null);
        when(transactionRepository.sumByTypeBetween(eq(TransactionType.EXPENSE), any(), any())).thenReturn(null);
        when(transactionRepository.countByDateBetween(any(), any())).thenReturn(0L);
        when(transactionRepository.sumByCategoryBetween(eq(TransactionType.EXPENSE), any(), any()))
                .thenReturn(List.of());
        when(budgetService.statusForMonth(DEC)).thenReturn(List.of());

        MonthlyReportResponse report = service.monthly(DEC);

        assertThat(report.totalIncome()).isEqualByComparingTo("0");
        assertThat(report.totalExpenses()).isEqualByComparingTo("0");
        assertThat(report.net()).isEqualByComparingTo("0");
        assertThat(report.totalIncome().scale()).isEqualTo(2);
    }
}
