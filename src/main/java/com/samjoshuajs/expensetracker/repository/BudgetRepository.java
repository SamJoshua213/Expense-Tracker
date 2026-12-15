package com.samjoshuajs.expensetracker.repository;

import com.samjoshuajs.expensetracker.domain.Budget;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

/**
 * Data access for budgets. A budget is unique per category per month.
 */
public interface BudgetRepository extends JpaRepository<Budget, Long> {

    Optional<Budget> findByCategoryIgnoreCaseAndMonth(String category, YearMonth month);

    boolean existsByCategoryIgnoreCaseAndMonth(String category, YearMonth month);

    List<Budget> findByMonthOrderByCategoryAsc(YearMonth month);
}
