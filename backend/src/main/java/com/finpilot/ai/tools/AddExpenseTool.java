package com.finpilot.ai.tools;

import com.finpilot.ai.Tool;
import com.finpilot.dto.ExpenseRequest;
import com.finpilot.dto.ExpenseResponse;
import com.finpilot.entity.CategoryType;
import com.finpilot.service.CategoryService;
import com.finpilot.service.ExpenseService;
import jakarta.validation.Validator;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

@Component
public class AddExpenseTool implements Tool {

    private final ExpenseService expenseService;
    private final CategoryService categoryService;
    private final Validator validator;

    public AddExpenseTool(ExpenseService expenseService, CategoryService categoryService, Validator validator) {
        this.expenseService = expenseService;
        this.categoryService = categoryService;
        this.validator = validator;
    }

    @Override
    public String name() {
        return "addExpense";
    }

    @Override
    public String description() {
        return "Records a new expense for the user. Creates the category if it doesn't already exist.";
    }

    @Override
    public Map<String, Object> parametersSchema() {
        return Map.of(
                "type", "OBJECT",
                "properties", Map.of(
                        "category", Map.of("type", "STRING", "description", "Category name, e.g. 'Groceries'"),
                        "amount", Map.of("type", "NUMBER", "description", "Expense amount, must be positive"),
                        "date", Map.of("type", "STRING", "description", "Date in YYYY-MM-DD format; defaults to today if omitted"),
                        "note", Map.of("type", "STRING", "description", "Optional free-text description")
                ),
                "required", List.of("category", "amount")
        );
    }

    @Override
    public Object execute(Long userId, Map<String, Object> arguments) {
        String categoryName = ToolArgs.getString(arguments, "category", null);
        BigDecimal amount = ToolArgs.getBigDecimal(arguments, "amount");
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("amount must be positive");
        }
        LocalDate date = ToolArgs.getDate(arguments, "date", LocalDate.now(ZoneOffset.UTC));
        String note = ToolArgs.getString(arguments, "note", null);

        Long categoryId = categoryName == null
                ? null
                : categoryService.resolveOrCreateIdByName(userId, categoryName, CategoryType.EXPENSE);

        ExpenseRequest request = new ExpenseRequest(categoryId, amount, note, date);
        ToolValidation.validate(validator, request);

        ExpenseResponse expense = expenseService.create(userId, request);

        return Map.of(
                "id", expense.id(),
                "category", expense.categoryName() == null ? "Uncategorized" : expense.categoryName(),
                "amount", expense.amount(),
                "date", expense.expenseDate().toString()
        );
    }
}
