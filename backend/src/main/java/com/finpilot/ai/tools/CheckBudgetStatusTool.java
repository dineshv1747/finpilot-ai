package com.finpilot.ai.tools;

import com.finpilot.ai.Tool;
import com.finpilot.entity.CategoryType;
import com.finpilot.service.BudgetService;
import com.finpilot.service.BudgetService.BudgetStatus;
import com.finpilot.service.CategoryService;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class CheckBudgetStatusTool implements Tool {

    private final BudgetService budgetService;
    private final CategoryService categoryService;

    public CheckBudgetStatusTool(BudgetService budgetService, CategoryService categoryService) {
        this.budgetService = budgetService;
        this.categoryService = categoryService;
    }

    @Override
    public String name() {
        return "checkBudgetStatus";
    }

    @Override
    public String description() {
        return "Checks how much of the user's budget for a category has been spent in the current period.";
    }

    @Override
    public Map<String, Object> parametersSchema() {
        return Map.of(
                "type", "OBJECT",
                "properties", Map.of(
                        "category", Map.of("type", "STRING", "description", "Category name, e.g. 'Groceries'")
                ),
                "required", List.of("category")
        );
    }

    @Override
    public Object execute(Long userId, Map<String, Object> arguments) {
        String categoryName = ToolArgs.getString(arguments, "category", null);
        if (categoryName == null) {
            throw new IllegalArgumentException("Missing required argument: category");
        }

        Long categoryId = categoryService.resolveOrCreateIdByName(userId, categoryName, CategoryType.EXPENSE);
        BudgetStatus status = budgetService.checkStatus(userId, categoryId);

        return Map.of(
                "category", status.categoryName() == null ? categoryName : status.categoryName(),
                "limit", status.limit(),
                "spent", status.spent(),
                "remaining", status.remaining(),
                "percentUsed", Math.round(status.percentUsed() * 10) / 10.0,
                "overBudget", status.overBudget(),
                "cycleStart", status.cycleStart().toString(),
                "cycleEnd", status.cycleEnd().toString()
        );
    }
}
