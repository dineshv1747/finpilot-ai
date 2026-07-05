package com.finpilot.service;

import com.finpilot.dto.BudgetRequest;
import com.finpilot.dto.BudgetResponse;
import com.finpilot.entity.Budget;
import com.finpilot.entity.Category;
import com.finpilot.exception.ResourceNotFoundException;
import com.finpilot.repository.BudgetRepository;
import com.finpilot.repository.CategoryRepository;
import com.finpilot.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BudgetService {

    private final BudgetRepository budgetRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;

    public BudgetService(BudgetRepository budgetRepository,
                          CategoryRepository categoryRepository,
                          UserRepository userRepository) {
        this.budgetRepository = budgetRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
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
