package com.samjoshuajs.expensetracker.repository;

import com.samjoshuajs.expensetracker.domain.Transaction;
import com.samjoshuajs.expensetracker.dto.TransactionFilter;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Turns the query parameters of the transaction list into one Specification.
 * Every filter is optional, so an empty filter matches everything.
 */
public final class TransactionSpecifications {

    private TransactionSpecifications() {
    }

    public static Specification<Transaction> from(TransactionFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (filter.getType() != null) {
                predicates.add(cb.equal(root.get("type"), filter.getType()));
            }
            if (hasText(filter.getCategory())) {
                predicates.add(cb.equal(cb.lower(root.get("category")),
                        filter.getCategory().trim().toLowerCase(Locale.ROOT)));
            }
            if (filter.getFrom() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("date"), filter.getFrom()));
            }
            if (filter.getTo() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("date"), filter.getTo()));
            }
            if (hasText(filter.getQ())) {
                String needle = "%" + filter.getQ().trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("note")), needle),
                        cb.like(cb.lower(root.get("category")), needle)));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
