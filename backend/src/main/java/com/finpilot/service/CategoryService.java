package com.finpilot.service;

import com.finpilot.dto.CategoryRequest;
import com.finpilot.dto.CategoryResponse;
import com.finpilot.entity.Category;
import com.finpilot.entity.CategoryType;
import com.finpilot.exception.ResourceNotFoundException;
import com.finpilot.repository.CategoryRepository;
import com.finpilot.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;

    public CategoryService(CategoryRepository categoryRepository, UserRepository userRepository) {
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public Page<CategoryResponse> list(Long userId, Pageable pageable) {
        return categoryRepository.findAllAccessible(userId, pageable).map(this::toResponse);
    }

    @Transactional
    public CategoryResponse create(Long userId, CategoryRequest request) {
        Category category = new Category();
        category.setName(request.name());
        category.setType(request.type());
        category.setUser(userRepository.getReferenceById(userId));
        category = categoryRepository.save(category);
        return toResponse(category);
    }

    @Transactional
    public CategoryResponse update(Long userId, Long id, CategoryRequest request) {
        Category category = categoryRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + id));
        category.setName(request.name());
        category.setType(request.type());
        return toResponse(category);
    }

    /**
     * Used by the AI agent tools, which work with human-readable category names,
     * not internal ids. Case-insensitive match against the user's own + global
     * categories; creates a new user-owned category if nothing matches.
     */
    @Transactional
    public Long resolveOrCreateIdByName(Long userId, String name, CategoryType type) {
        return categoryRepository.findAccessibleByName(userId, name)
                .map(Category::getId)
                .orElseGet(() -> create(userId, new CategoryRequest(name, type)).id());
    }

    @Transactional
    public void delete(Long userId, Long id) {
        Category category = categoryRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + id));
        categoryRepository.delete(category);
    }

    private CategoryResponse toResponse(Category category) {
        return new CategoryResponse(category.getId(), category.getName(), category.getType(), category.getUser() == null);
    }
}
