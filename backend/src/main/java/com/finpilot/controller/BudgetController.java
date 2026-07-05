package com.finpilot.controller;

import com.finpilot.dto.BudgetRequest;
import com.finpilot.dto.BudgetResponse;
import com.finpilot.security.AuthenticatedUser;
import com.finpilot.service.BudgetService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/budgets")
public class BudgetController {

    private final BudgetService budgetService;

    public BudgetController(BudgetService budgetService) {
        this.budgetService = budgetService;
    }

    @GetMapping
    public PagedModel<BudgetResponse> list(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PageableDefault(size = 20, sort = "startDate", direction = Sort.Direction.DESC) Pageable pageable) {
        return new PagedModel<>(budgetService.list(principal.id(), pageable));
    }

    @GetMapping("/{id}")
    public BudgetResponse get(@AuthenticationPrincipal AuthenticatedUser principal, @PathVariable Long id) {
        return budgetService.get(principal.id(), id);
    }

    @PostMapping
    public ResponseEntity<BudgetResponse> create(@AuthenticationPrincipal AuthenticatedUser principal,
                                                  @Valid @RequestBody BudgetRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(budgetService.create(principal.id(), request));
    }

    @PutMapping("/{id}")
    public BudgetResponse update(@AuthenticationPrincipal AuthenticatedUser principal,
                                  @PathVariable Long id,
                                  @Valid @RequestBody BudgetRequest request) {
        return budgetService.update(principal.id(), id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal AuthenticatedUser principal, @PathVariable Long id) {
        budgetService.delete(principal.id(), id);
        return ResponseEntity.noContent().build();
    }
}
