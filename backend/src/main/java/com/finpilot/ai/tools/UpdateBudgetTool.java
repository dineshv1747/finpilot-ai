package com.finpilot.ai.tools;

import com.finpilot.ai.Tool;
import com.finpilot.dto.BudgetResponse;
import com.finpilot.entity.CategoryType;
import com.finpilot.service.BudgetService;
import com.finpilot.service.CategoryService;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Component
public class UpdateBudgetTool implements Tool {

    private final BudgetService budgetService;
    private final CategoryService categoryService;

    public UpdateBudgetTool(BudgetService budgetService, CategoryService categoryService) {
        this.budgetService = budgetService;
        this.categoryService = categoryService;
    }

    @Override
    public String name() {
        return "updateBudget";
    }

    @Override
    public String description() {
        return "Sets or updates the user's monthly budget limit for a category. Creates the budget "
                + "(and category, if needed) if none exists yet.";
    }

    @Override
    public Map<String, Object> parametersSchema() {
        return Map.of(
                "type", "OBJECT",
                "properties", Map.of(
                        "category", Map.of("type", "STRING", "description", "Category name, e.g. 'Groceries'"),
                        "amount", Map.of("type", "NUMBER", "description", "New budget limit, must be positive")
                ),
                "required", List.of("category", "amount")
        );
    }

    @Override
    public Object execute(Long userId, Map<String, Object> arguments) {
        String categoryName = ToolArgs.getString(arguments, "category", null);
        if (categoryName == null) {
            throw new IllegalArgumentException("Missing required argument: category");
        }
        BigDecimal amount = ToolArgs.getBigDecimal(arguments, "amount");
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("amount must be positive");
        }

        Long categoryId = categoryService.resolveOrCreateIdByName(userId, categoryName, CategoryType.EXPENSE);
        BudgetResponse budget = budgetService.upsertByCategoryId(userId, categoryId, amount);

        return Map.of(
                "category", budget.categoryName() == null ? categoryName : budget.categoryName(),
                "amountLimit", budget.amountLimit(),
                "period", budget.period(),
                "startDate", budget.startDate().toString()
        );
    }
}
