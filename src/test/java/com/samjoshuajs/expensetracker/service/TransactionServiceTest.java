package com.samjoshuajs.expensetracker.service;

import com.samjoshuajs.expensetracker.domain.Transaction;
import com.samjoshuajs.expensetracker.domain.TransactionType;
import com.samjoshuajs.expensetracker.dto.PageResponse;
import com.samjoshuajs.expensetracker.dto.TransactionFilter;
import com.samjoshuajs.expensetracker.dto.TransactionRequest;
import com.samjoshuajs.expensetracker.dto.TransactionResponse;
import com.samjoshuajs.expensetracker.exception.BadRequestException;
import com.samjoshuajs.expensetracker.exception.ResourceNotFoundException;
import com.samjoshuajs.expensetracker.repository.TransactionRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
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
 * Unit tests for the transaction service. The repository is mocked, so these
 * cover the rules and the mapping, not the database.
 */
@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private TransactionRepository repository;

    @InjectMocks
    private TransactionService service;

    private static Transaction transaction(long id, String category, TransactionType type, String amount) {
        Transaction transaction = new Transaction(new BigDecimal(amount), type, category,
                LocalDate.of(2026, 12, 3), "note");
        ReflectionTestUtils.setField(transaction, "id", id);
        return transaction;
    }

    @Test
    @DisplayName("create rounds the amount to two decimals and tidies the category")
    void createNormalisesInput() {
        when(repository.save(any(Transaction.class))).thenAnswer(invocation -> {
            Transaction saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 11L);
            return saved;
        });

        TransactionResponse response = service.create(new TransactionRequest(
                new BigDecimal("12.5"), TransactionType.EXPENSE, "  food   & dining ", LocalDate.of(2026, 12, 3),
                "  lunch with the team  "));

        assertThat(response.id()).isEqualTo(11L);
        assertThat(response.amount()).isEqualByComparingTo("12.50");
        assertThat(response.amount().scale()).isEqualTo(2);
        assertThat(response.category()).isEqualTo("Food & dining");
        assertThat(response.note()).isEqualTo("lunch with the team");
    }

    @Test
    @DisplayName("create turns a blank note into null")
    void createBlanksNote() {
        when(repository.save(any(Transaction.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TransactionResponse response = service.create(new TransactionRequest(
                new BigDecimal("100.00"), TransactionType.INCOME, "salary", LocalDate.of(2026, 12, 1), "   "));

        assertThat(response.note()).isNull();
        assertThat(response.category()).isEqualTo("Salary");
    }

    @Test
    @DisplayName("get returns the mapped transaction")
    void getReturnsTransaction() {
        when(repository.findById(1L)).thenReturn(Optional.of(
                transaction(1L, "Food", TransactionType.EXPENSE, "250.00")));

        TransactionResponse response = service.get(1L);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.category()).isEqualTo("Food");
        assertThat(response.type()).isEqualTo(TransactionType.EXPENSE);
    }

    @Test
    @DisplayName("get throws when the id does not exist")
    void getThrowsWhenMissing() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    @DisplayName("update replaces the editable fields")
    void updateReplacesFields() {
        when(repository.findById(1L)).thenReturn(Optional.of(
                transaction(1L, "Food", TransactionType.EXPENSE, "250.00")));
        when(repository.save(any(Transaction.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TransactionResponse response = service.update(1L, new TransactionRequest(
                new BigDecimal("199.99"), TransactionType.INCOME, "freelance", LocalDate.of(2026, 12, 9), "side gig"));

        assertThat(response.amount()).isEqualByComparingTo("199.99");
        assertThat(response.type()).isEqualTo(TransactionType.INCOME);
        assertThat(response.category()).isEqualTo("Freelance");
        assertThat(response.date()).isEqualTo(LocalDate.of(2026, 12, 9));
        assertThat(response.note()).isEqualTo("side gig");
    }

    @Test
    @DisplayName("update throws when the id does not exist")
    void updateThrowsWhenMissing() {
        when(repository.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(42L, new TransactionRequest(
                new BigDecimal("1.00"), TransactionType.EXPENSE, "food", LocalDate.of(2026, 12, 1), null)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("delete removes an existing transaction")
    void deleteRemovesTransaction() {
        Transaction existing = transaction(1L, "Food", TransactionType.EXPENSE, "250.00");
        when(repository.findById(1L)).thenReturn(Optional.of(existing));

        service.delete(1L);

        verify(repository).delete(existing);
    }

    @Test
    @DisplayName("delete throws when the id does not exist")
    void deleteThrowsWhenMissing() {
        when(repository.findById(8L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(8L)).isInstanceOf(ResourceNotFoundException.class);
        verify(repository, never()).delete(any(Transaction.class));
    }

    @Test
    @DisplayName("list maps a page and returns the paging metadata")
    void listMapsPage() {
        Pageable pageable = PageRequest.of(0, 2);
        when(repository.findAll(org.mockito.ArgumentMatchers.<Specification<Transaction>>any(), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(transaction(1L, "Food", TransactionType.EXPENSE, "250.00")),
                        pageable, 3));

        PageResponse<TransactionResponse> page = service.list(new TransactionFilter(), pageable);

        assertThat(page.content()).hasSize(1);
        assertThat(page.totalElements()).isEqualTo(3);
        assertThat(page.totalPages()).isEqualTo(2);
        assertThat(page.first()).isTrue();
        assertThat(page.last()).isFalse();
    }

    @Test
    @DisplayName("list rejects a date range that runs backwards")
    void listRejectsInvertedRange() {
        TransactionFilter filter = new TransactionFilter();
        filter.setFrom(LocalDate.of(2026, 12, 10));
        filter.setTo(LocalDate.of(2026, 12, 1));

        assertThatThrownBy(() -> service.list(filter, PageRequest.of(0, 20)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("'from' must be on or before 'to'");
        verify(repository, never()).findAll(
                org.mockito.ArgumentMatchers.<Specification<Transaction>>any(), any(Pageable.class));
    }

    @Test
    @DisplayName("category normalisation collapses spaces and capitalises the first letter")
    void normalisesCategories() {
        assertThat(TransactionService.normalizeCategory("  food  ")).isEqualTo("Food");
        assertThat(TransactionService.normalizeCategory("food   &  dining")).isEqualTo("Food & dining");
        assertThat(TransactionService.normalizeCategory("AWS")).isEqualTo("AWS");
    }
}
