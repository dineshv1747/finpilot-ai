package com.finpilot.repository;

import com.finpilot.entity.Expense;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    Page<Expense> findAllByUserId(Long userId, Pageable pageable);

    Optional<Expense> findByIdAndUserId(Long id, Long userId);

    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM Expense e "
            + "WHERE e.user.id = :userId AND e.expenseDate BETWEEN :start AND :end")
    BigDecimal sumByUserIdAndDateRange(@Param("userId") Long userId,
                                        @Param("start") LocalDate start,
                                        @Param("end") LocalDate end);

    @Query("SELECT new com.finpilot.repository.CategoryTotal(COALESCE(c.name, 'Uncategorized'), SUM(e.amount)) "
            + "FROM Expense e LEFT JOIN e.category c "
            + "WHERE e.user.id = :userId AND e.expenseDate BETWEEN :start AND :end "
            + "GROUP BY c.name")
    List<CategoryTotal> sumByCategoryForUserAndDateRange(@Param("userId") Long userId,
                                                           @Param("start") LocalDate start,
                                                           @Param("end") LocalDate end);

    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM Expense e "
            + "WHERE e.user.id = :userId AND e.category.id = :categoryId AND e.expenseDate BETWEEN :start AND :end")
    BigDecimal sumByUserIdAndCategoryIdAndDateRange(@Param("userId") Long userId,
                                                      @Param("categoryId") Long categoryId,
                                                      @Param("start") LocalDate start,
                                                      @Param("end") LocalDate end);
}
