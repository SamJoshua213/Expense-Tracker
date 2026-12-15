package com.samjoshuajs.expensetracker.repository;

import com.samjoshuajs.expensetracker.domain.Transaction;
import com.samjoshuajs.expensetracker.domain.TransactionType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Data access for transactions. Filtering for the list endpoint is built from
 * Specifications; the report queries live here because they are aggregates.
 */
public interface TransactionRepository
        extends JpaRepository<Transaction, Long>, JpaSpecificationExecutor<Transaction> {

    @Query("""
            select coalesce(sum(t.amount), 0)
            from Transaction t
            where t.type = :type and t.date between :from and :to
            """)
    BigDecimal sumByTypeBetween(@Param("type") TransactionType type,
                                @Param("from") LocalDate from,
                                @Param("to") LocalDate to);

    @Query("""
            select t.category as category, sum(t.amount) as total
            from Transaction t
            where t.type = :type and t.date between :from and :to
            group by t.category
            order by sum(t.amount) desc
            """)
    List<CategoryTotal> sumByCategoryBetween(@Param("type") TransactionType type,
                                             @Param("from") LocalDate from,
                                             @Param("to") LocalDate to);

    long countByDateBetween(LocalDate from, LocalDate to);

    /** Projection for {@link #sumByCategoryBetween}. */
    interface CategoryTotal {
        String getCategory();

        BigDecimal getTotal();
    }
}
