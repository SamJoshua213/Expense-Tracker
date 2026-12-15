package com.samjoshuajs.expensetracker.service;

import com.samjoshuajs.expensetracker.domain.Budget;
import com.samjoshuajs.expensetracker.domain.TransactionType;
import com.samjoshuajs.expensetracker.dto.BudgetRequest;
import com.samjoshuajs.expensetracker.dto.BudgetResponse;
import com.samjoshuajs.expensetracker.dto.BudgetStatusResponse;
import com.samjoshuajs.expensetracker.exception.DuplicateResourceException;
import com.samjoshuajs.expensetracker.exception.ResourceNotFoundException;
import com.samjoshuajs.expensetracker.repository.BudgetRepository;
import com.samjoshuajs.expensetracker.repository.TransactionRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for the budget service: uniqueness, and the budget against
 * actual spending maths including overspend.
 */
@ExtendWith(MockitoExtension.class)
class BudgetServiceTest {

    private static final YearMonth DEC = YearMonth.of(2026, 12);

    @Mock
    private BudgetRepository budgetRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @InjectMocks
    private BudgetService service;

    private static Budget budget(long id, String category, String limit) {
        Budget budget = new Budget(category, DEC, new BigDecimal(limit));
        ReflectionTestUtils.setField(budget, "id", id);
        return budget;
    }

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
    @DisplayName("create tidies the category and rounds the limit")
    void createNormalises() {
        when(budgetRepository.existsByCategoryIgnoreCaseAndMonth("Food", DEC)).thenReturn(false);
        when(budgetRepository.save(any(Budget.class))).thenAnswer(invocation -> {
            Budget saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 5L);
            return saved;
        });

        BudgetResponse response = service.create(
                new BudgetRequest("  food ", DEC, new BigDecimal("500")));

        assertThat(response.id()).isEqualTo(5L);
        assertThat(response.category()).isEqualTo("Food");
        assertThat(response.month()).isEqualTo(DEC);
        assertThat(response.limit()).isEqualByComparingTo("500.00");
        assertThat(response.limit().scale()).isEqualTo(2);
    }

    @Test
    @DisplayName("create refuses a second budget for the same category and month")
    void createRefusesDuplicate() {
        when(budgetRepository.existsByCategoryIgnoreCaseAndMonth("Food", DEC)).thenReturn(true);

        assertThatThrownBy(() -> service.create(new BudgetRequest("Food", DEC, new BigDecimal("300"))))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("Food")
                .hasMessageContaining("2026-12");
        verify(budgetRepository, never()).save(any(Budget.class));
    }

    @Test
    @DisplayName("get returns the mapped budget")
    void getReturnsBudget() {
        when(budgetRepository.findById(1L)).thenReturn(Optional.of(budget(1L, "Food", "500.00")));

        BudgetResponse response = service.get(1L);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.category()).isEqualTo("Food");
    }

    @Test
    @DisplayName("get throws when the id does not exist")
    void getThrowsWhenMissing() {
        when(budgetRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(9L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("update changes the limit in place")
    void updateChangesLimit() {
        when(budgetRepository.findById(1L)).thenReturn(Optional.of(budget(1L, "Food", "500.00")));
        when(budgetRepository.save(any(Budget.class))).thenAnswer(invocation -> invocation.getArgument(0));

        BudgetResponse response = service.update(1L, new BudgetRequest("Food", DEC, new BigDecimal("650")));

        assertThat(response.limit()).isEqualByComparingTo("650.00");
    }

    @Test
    @DisplayName("update refuses to move onto a budget that already exists")
    void updateRefusesCollision() {
        when(budgetRepository.findById(1L)).thenReturn(Optional.of(budget(1L, "Food", "500.00")));
        when(budgetRepository.existsByCategoryIgnoreCaseAndMonth("Travel", DEC)).thenReturn(true);

        assertThatThrownBy(() -> service.update(1L, new BudgetRequest("Travel", DEC, new BigDecimal("200"))))
                .isInstanceOf(DuplicateResourceException.class);
        verify(budgetRepository, never()).save(any(Budget.class));
    }

    @Test
    @DisplayName("update throws when the id does not exist")
    void updateThrowsWhenMissing() {
        when(budgetRepository.findById(3L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(3L, new BudgetRequest("Food", DEC, new BigDecimal("100"))))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("delete throws when the id does not exist")
    void deleteThrowsWhenMissing() {
        when(budgetRepository.findById(4L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(4L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("statusForMonth reports what is left and flags overspend")
    void statusReportsOverspend() {
        when(budgetRepository.findByMonthOrderByCategoryAsc(DEC)).thenReturn(List.of(
                budget(1L, "Food", "500.00"),
                budget(2L, "Transport", "100.00")));
        when(transactionRepository.sumByCategoryBetween(TransactionType.EXPENSE, DEC.atDay(1), DEC.atEndOfMonth()))
                .thenReturn(List.of(
                        new CategoryRow("Food", new BigDecimal("300.00")),
                        new CategoryRow("Transport", new BigDecimal("120.00"))));

        List<BudgetStatusResponse> statuses = service.statusForMonth(DEC);

        assertThat(statuses).hasSize(2);
        BudgetStatusResponse food = statuses.get(0);
        assertThat(food.spent()).isEqualByComparingTo("300.00");
        assertThat(food.remaining()).isEqualByComparingTo("200.00");
        assertThat(food.overBudget()).isFalse();
        assertThat(food.overBy()).isEqualByComparingTo("0");

        BudgetStatusResponse transport = statuses.get(1);
        assertThat(transport.spent()).isEqualByComparingTo("120.00");
        assertThat(transport.remaining()).isEqualByComparingTo("-20.00");
        assertThat(transport.overBudget()).isTrue();
        assertThat(transport.overBy()).isEqualByComparingTo("20.00");
    }

    @Test
    @DisplayName("statusForMonth treats a budget with no spending as untouched")
    void statusHandlesNoSpending() {
        when(budgetRepository.findByMonthOrderByCategoryAsc(DEC)).thenReturn(List.of(budget(1L, "Travel", "400.00")));
        when(transactionRepository.sumByCategoryBetween(TransactionType.EXPENSE, DEC.atDay(1), DEC.atEndOfMonth()))
                .thenReturn(List.of());

        List<BudgetStatusResponse> statuses = service.statusForMonth(DEC);

        assertThat(statuses).hasSize(1);
        assertThat(statuses.get(0).spent()).isEqualByComparingTo("0");
        assertThat(statuses.get(0).remaining()).isEqualByComparingTo("400.00");
    }

    @Test
    @DisplayName("statusForMonth matches spending to a budget regardless of case")
    void statusMatchesCategoryCaseInsensitively() {
        when(budgetRepository.findByMonthOrderByCategoryAsc(DEC)).thenReturn(List.of(budget(1L, "food", "500.00")));
        when(transactionRepository.sumByCategoryBetween(TransactionType.EXPENSE, DEC.atDay(1), DEC.atEndOfMonth()))
                .thenReturn(List.of(new CategoryRow("FOOD", new BigDecimal("450.00"))));

        List<BudgetStatusResponse> statuses = service.statusForMonth(DEC);

        assertThat(statuses.get(0).spent()).isEqualByComparingTo("450.00");
        assertThat(statuses.get(0).remaining()).isEqualByComparingTo("50.00");
    }

    @Test
    @DisplayName("statusForMonth returns nothing when no budgets are set")
    void statusHandlesNoBudgets() {
        when(budgetRepository.findByMonthOrderByCategoryAsc(DEC)).thenReturn(List.of());

        assertThat(service.statusForMonth(DEC)).isEmpty();
        verify(transactionRepository, never()).sumByCategoryBetween(any(), any(LocalDate.class), any(LocalDate.class));
    }

    @Test
    @DisplayName("delete removes an existing budget")
    void deleteRemovesBudget() {
        Budget existing = budget(1L, "Food", "500.00");
        when(budgetRepository.findById(1L)).thenReturn(Optional.of(existing));

        service.delete(1L);

        verify(budgetRepository).delete(existing);
    }
}
