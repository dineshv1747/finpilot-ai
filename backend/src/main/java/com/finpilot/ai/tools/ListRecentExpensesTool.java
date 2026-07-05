package com.finpilot.ai.tools;

import com.finpilot.ai.Tool;
import com.finpilot.dto.ExpenseResponse;
import com.finpilot.service.ExpenseService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class ListRecentExpensesTool implements Tool {

    private static final int DEFAULT_LIMIT = 10;
    private static final int MAX_LIMIT = 50;

    private final ExpenseService expenseService;

    public ListRecentExpensesTool(ExpenseService expenseService) {
        this.expenseService = expenseService;
    }

    @Override
    public String name() {
        return "listRecentExpenses";
    }

    @Override
    public String description() {
        return "Lists the user's most recent expenses, newest first.";
    }

    @Override
    public Map<String, Object> parametersSchema() {
        return Map.of(
                "type", "OBJECT",
                "properties", Map.of(
                        "limit", Map.of("type", "NUMBER", "description", "Max number of expenses to return; defaults to 10")
                )
        );
    }

    @Override
    public Object execute(Long userId, Map<String, Object> arguments) {
        int limit = Math.min(ToolArgs.getInt(arguments, "limit", DEFAULT_LIMIT), MAX_LIMIT);
        var page = expenseService.list(userId, PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "expenseDate")));

        return page.getContent().stream()
                .map(this::toMap)
                .toList();
    }

    private Map<String, Object> toMap(ExpenseResponse expense) {
        Map<String, Object> map = new java.util.HashMap<>();
        map.put("id", expense.id());
        map.put("category", expense.categoryName() == null ? "Uncategorized" : expense.categoryName());
        map.put("amount", expense.amount());
        map.put("description", expense.description());
        map.put("date", expense.expenseDate().toString());
        return map;
    }
}
