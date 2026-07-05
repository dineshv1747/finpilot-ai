package com.finpilot.ai.tools;

import com.finpilot.ai.Tool;
import com.finpilot.repository.CategoryTotal;
import com.finpilot.service.ExpenseService;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Component
public class GetSpendingSummaryTool implements Tool {

    private final ExpenseService expenseService;

    public GetSpendingSummaryTool(ExpenseService expenseService) {
        this.expenseService = expenseService;
    }

    @Override
    public String name() {
        return "getSpendingSummary";
    }

    @Override
    public String description() {
        return "Returns the user's total spending and a per-category breakdown for a given period.";
    }

    @Override
    public Map<String, Object> parametersSchema() {
        return Map.of(
                "type", "OBJECT",
                "properties", Map.of(
                        "period", Map.of("type", "STRING", "description", "One of 'week', 'month', 'year'; defaults to 'month'")
                )
        );
    }

    @Override
    public Object execute(Long userId, Map<String, Object> arguments) {
        String period = ToolArgs.getString(arguments, "period", "month");
        PeriodResolver.Range range = PeriodResolver.resolve(period);

        BigDecimal total = expenseService.totalForPeriod(userId, range.start(), range.end());
        List<CategoryTotal> byCategory = expenseService.totalsByCategoryForPeriod(userId, range.start(), range.end());

        return Map.of(
                "period", period,
                "start", range.start().toString(),
                "end", range.end().toString(),
                "total", total,
                "byCategory", byCategory.stream()
                        .map(ct -> Map.of("category", ct.categoryName(), "total", ct.total()))
                        .toList()
        );
    }
}
