package com.finpilot.service;

import com.finpilot.dto.ExpenseRequest;
import com.finpilot.dto.ExpenseResponse;
import com.finpilot.entity.Category;
import com.finpilot.entity.Expense;
import com.finpilot.exception.ResourceNotFoundException;
import com.finpilot.repository.CategoryRepository;
import com.finpilot.repository.CategoryTotal;
import com.finpilot.repository.ExpenseRepository;
import com.finpilot.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Service
public class ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;

    public ExpenseService(ExpenseRepository expenseRepository,
                           CategoryRepository categoryRepository,
                           UserRepository userRepository) {
        this.expenseRepository = expenseRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public Page<ExpenseResponse> list(Long userId, Pageable pageable) {
        return expenseRepository.findAllByUserId(userId, pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public ExpenseResponse get(Long userId, Long id) {
        return toResponse(requireOwned(userId, id));
    }

    @Transactional
    public ExpenseResponse create(Long userId, ExpenseRequest request) {
        Expense expense = new Expense();
        expense.setUser(userRepository.getReferenceById(userId));
        expense.setCategory(resolveCategory(userId, request.categoryId()));
        expense.setAmount(request.amount());
        expense.setDescription(request.description());
        expense.setExpenseDate(request.expenseDate());
        expense.setCreatedAt(OffsetDateTime.now(ZoneOffset.UTC));
        expense = expenseRepository.save(expense);
        return toResponse(expense);
    }

    @Transactional
    public ExpenseResponse update(Long userId, Long id, ExpenseRequest request) {
        Expense expense = requireOwned(userId, id);
        expense.setCategory(resolveCategory(userId, request.categoryId()));
        expense.setAmount(request.amount());
        expense.setDescription(request.description());
        expense.setExpenseDate(request.expenseDate());
        return toResponse(expense);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        expenseRepository.delete(requireOwned(userId, id));
    }

    @Transactional(readOnly = true)
    public BigDecimal totalForPeriod(Long userId, LocalDate start, LocalDate end) {
        return expenseRepository.sumByUserIdAndDateRange(userId, start, end);
    }

    @Transactional(readOnly = true)
    public List<CategoryTotal> totalsByCategoryForPeriod(Long userId, LocalDate start, LocalDate end) {
        return expenseRepository.sumByCategoryForUserAndDateRange(userId, start, end);
    }

    @Transactional(readOnly = true)
    public BigDecimal totalForCategoryAndPeriod(Long userId, Long categoryId, LocalDate start, LocalDate end) {
        return expenseRepository.sumByUserIdAndCategoryIdAndDateRange(userId, categoryId, start, end);
    }

    /**
     * Simple linear projection: trailing-30-day daily average * period length.
     * Deliberately basic - no forecasting model/infra exists yet.
     */
    @Transactional(readOnly = true)
    public BigDecimal forecastForPeriod(Long userId, int periodDays) {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        BigDecimal trailingTotal = totalForPeriod(userId, today.minusDays(30), today);
        BigDecimal dailyAverage = trailingTotal.divide(BigDecimal.valueOf(30), 4, RoundingMode.HALF_UP);
        return dailyAverage.multiply(BigDecimal.valueOf(periodDays)).setScale(2, RoundingMode.HALF_UP);
    }

    private Expense requireOwned(Long userId, Long id) {
        return expenseRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Expense not found: " + id));
    }

    private Category resolveCategory(Long userId, Long categoryId) {
        if (categoryId == null) {
            return null;
        }
        return categoryRepository.findAccessibleById(categoryId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + categoryId));
    }

    private ExpenseResponse toResponse(Expense expense) {
        Category category = expense.getCategory();
        return new ExpenseResponse(
                expense.getId(),
                category == null ? null : category.getId(),
                category == null ? null : category.getName(),
                expense.getAmount(),
                expense.getDescription(),
                expense.getExpenseDate(),
                expense.getCreatedAt()
        );
    }
}
