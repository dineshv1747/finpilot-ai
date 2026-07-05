package com.finpilot.ai.tools;

import com.finpilot.ai.Tool;
import com.finpilot.service.ExpenseService;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;

@Component
public class GetForecastTool implements Tool {

    private final ExpenseService expenseService;

    public GetForecastTool(ExpenseService expenseService) {
        this.expenseService = expenseService;
    }

    @Override
    public String name() {
        return "getForecast";
    }

    @Override
    public String description() {
        return "Projects the user's expected spending for a future period, based on a simple trailing-30-day "
                + "daily average - a linear estimate, not a sophisticated model.";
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
        int days = PeriodResolver.daysIn(period);
        BigDecimal forecast = expenseService.forecastForPeriod(userId, days);

        return Map.of(
                "period", period,
                "estimatedSpend", forecast,
                "basis", "trailing 30-day daily average projected over " + days + " days"
        );
    }
}
