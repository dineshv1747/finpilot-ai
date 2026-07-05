package com.finpilot.service;

import com.finpilot.dto.ExpenseRequest;
import com.finpilot.dto.ExpenseResponse;
import com.finpilot.entity.Category;
import com.finpilot.entity.Expense;
import com.finpilot.exception.ResourceNotFoundException;
import com.finpilot.repository.CategoryRepository;
import com.finpilot.repository.ExpenseRepository;
import com.finpilot.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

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
