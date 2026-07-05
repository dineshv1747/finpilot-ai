package com.finpilot.service;

import com.finpilot.dto.BudgetRequest;
import com.finpilot.dto.BudgetResponse;
import com.finpilot.entity.Budget;
import com.finpilot.entity.BudgetPeriod;
import com.finpilot.entity.Category;
import com.finpilot.exception.ResourceNotFoundException;
import com.finpilot.repository.BudgetRepository;
import com.finpilot.repository.CategoryRepository;
import com.finpilot.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

@Service
public class BudgetService {

    public record BudgetStatus(
            Long budgetId,
            String categoryName,
            BigDecimal limit,
            BigDecimal spent,
            BigDecimal remaining,
            double percentUsed,
            boolean overBudget,
            LocalDate cycleStart,
            LocalDate cycleEnd
    ) {
    }

    private final BudgetRepository budgetRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final ExpenseService expenseService;

    public BudgetService(BudgetRepository budgetRepository,
                          CategoryRepository categoryRepository,
                          UserRepository userRepository,
                          ExpenseService expenseService) {
        this.budgetRepository = budgetRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.expenseService = expenseService;
    }

    @Transactional(readOnly = true)
    public Page<BudgetResponse> list(Long userId, Pageable pageable) {
        return budgetRepository.findAllByUserId(userId, pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public BudgetResponse get(Long userId, Long id) {
        return toResponse(requireOwned(userId, id));
    }

    @Transactional
    public BudgetResponse create(Long userId, BudgetRequest request) {
        Budget budget = new Budget();
        budget.setUser(userRepository.getReferenceById(userId));
        budget.setCategory(resolveCategory(userId, request.categoryId()));
        budget.setAmountLimit(request.amountLimit());
        budget.setPeriod(request.period());
        budget.setStartDate(request.startDate());
        budget = budgetRepository.save(budget);
        return toResponse(budget);
    }

    @Transactional
    public BudgetResponse update(Long userId, Long id, BudgetRequest request) {
        Budget budget = requireOwned(userId, id);
        budget.setCategory(resolveCategory(userId, request.categoryId()));
        budget.setAmountLimit(request.amountLimit());
        budget.setPeriod(request.period());
        budget.setStartDate(request.startDate());
        return toResponse(budget);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        budgetRepository.delete(requireOwned(userId, id));
    }

    /**
     * Used by the AI agent's updateBudget tool - creates a budget (default
     * MONTHLY, starting today) if the user has none yet for this category.
     */
    @Transactional
    public BudgetResponse upsertByCategoryId(Long userId, Long categoryId, BigDecimal amountLimit) {
        Budget budget = budgetRepository.findByUserIdAndCategoryId(userId, categoryId).orElseGet(() -> {
            Budget fresh = new Budget();
            fresh.setUser(userRepository.getReferenceById(userId));
            fresh.setCategory(resolveCategory(userId, categoryId));
            fresh.setPeriod(BudgetPeriod.MONTHLY);
            fresh.setStartDate(LocalDate.now(ZoneOffset.UTC));
            return fresh;
        });
        budget.setAmountLimit(amountLimit);
        return toResponse(budgetRepository.save(budget));
    }

    @Transactional(readOnly = true)
    public BudgetStatus checkStatus(Long userId, Long categoryId) {
        Budget budget = budgetRepository.findByUserIdAndCategoryId(userId, categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("No budget set for this category"));

        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        LocalDate cycleStart;
        LocalDate cycleEnd;
        if (budget.getPeriod() == BudgetPeriod.WEEKLY) {
            long daysSinceStart = ChronoUnit.DAYS.between(budget.getStartDate(), today);
            long cycleIndex = Math.floorDiv(daysSinceStart, 7);
            cycleStart = budget.getStartDate().plusDays(cycleIndex * 7);
            cycleEnd = cycleStart.plusDays(6);
        } else {
            long monthsSinceStart = ChronoUnit.MONTHS.between(
                    budget.getStartDate().withDayOfMonth(1), today.withDayOfMonth(1));
            cycleStart = budget.getStartDate().plusMonths(monthsSinceStart);
            cycleEnd = cycleStart.plusMonths(1).minusDays(1);
        }

        BigDecimal spent = expenseService.totalForCategoryAndPeriod(userId, categoryId, cycleStart, cycleEnd);
        BigDecimal limit = budget.getAmountLimit();
        BigDecimal remaining = limit.subtract(spent);
        double percentUsed = limit.signum() == 0
                ? 0
                : spent.divide(limit, 4, RoundingMode.HALF_UP).doubleValue() * 100;

        return new BudgetStatus(
                budget.getId(),
                budget.getCategory() == null ? null : budget.getCategory().getName(),
                limit,
                spent,
                remaining,
                percentUsed,
                spent.compareTo(limit) > 0,
                cycleStart,
                cycleEnd
        );
    }

    private Budget requireOwned(Long userId, Long id) {
        return budgetRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Budget not found: " + id));
    }

    private Category resolveCategory(Long userId, Long categoryId) {
        if (categoryId == null) {
            return null;
        }
        return categoryRepository.findAccessibleById(categoryId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + categoryId));
    }

    private BudgetResponse toResponse(Budget budget) {
        Category category = budget.getCategory();
        return new BudgetResponse(
                budget.getId(),
                category == null ? null : category.getId(),
                category == null ? null : category.getName(),
                budget.getAmountLimit(),
                budget.getPeriod(),
                budget.getStartDate()
        );
    }
}
