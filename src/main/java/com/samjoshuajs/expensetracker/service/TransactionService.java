package com.samjoshuajs.expensetracker.service;

import com.samjoshuajs.expensetracker.domain.Transaction;
import com.samjoshuajs.expensetracker.dto.PageResponse;
import com.samjoshuajs.expensetracker.dto.TransactionFilter;
import com.samjoshuajs.expensetracker.dto.TransactionRequest;
import com.samjoshuajs.expensetracker.dto.TransactionResponse;
import com.samjoshuajs.expensetracker.exception.BadRequestException;
import com.samjoshuajs.expensetracker.exception.ResourceNotFoundException;
import com.samjoshuajs.expensetracker.repository.TransactionRepository;
import com.samjoshuajs.expensetracker.repository.TransactionSpecifications;
import com.samjoshuajs.expensetracker.util.Money;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Business rules for transactions: normalising input, filtering, and the
 * plain CRUD paths.
 */
@Service
@Transactional
public class TransactionService {

    private final TransactionRepository repository;

    public TransactionService(TransactionRepository repository) {
        this.repository = repository;
    }

    public TransactionResponse create(TransactionRequest request) {
        Transaction transaction = new Transaction(
                Money.scale(request.amount()),
                request.type(),
                normalizeCategory(request.category()),
                request.date(),
                trimToNull(request.note()));
        return TransactionResponse.from(repository.save(transaction));
    }

    @Transactional(readOnly = true)
    public TransactionResponse get(Long id) {
        return TransactionResponse.from(find(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<TransactionResponse> list(TransactionFilter filter, Pageable pageable) {
        if (filter.getFrom() != null && filter.getTo() != null && filter.getFrom().isAfter(filter.getTo())) {
            throw new BadRequestException("'from' must be on or before 'to'");
        }
        Page<Transaction> page = repository.findAll(TransactionSpecifications.from(filter), pageable);
        return PageResponse.from(page, TransactionResponse::from);
    }

    public TransactionResponse update(Long id, TransactionRequest request) {
        Transaction transaction = find(id);
        transaction.updateFrom(
                Money.scale(request.amount()),
                request.type(),
                normalizeCategory(request.category()),
                request.date(),
                trimToNull(request.note()));
        return TransactionResponse.from(repository.save(transaction));
    }

    public void delete(Long id) {
        repository.delete(find(id));
    }

    private Transaction find(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.forTransaction(id));
    }

    /**
     * Categories are trimmed, inner whitespace is collapsed and the first
     * letter is capitalised, so "food" and "Food" end up in the same bucket
     * and monthly reports group cleanly.
     */
    static String normalizeCategory(String category) {
        String collapsed = category.trim().replaceAll("\\s+", " ");
        if (collapsed.isEmpty()) {
            return collapsed;
        }
        return Character.toUpperCase(collapsed.charAt(0)) + collapsed.substring(1);
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
