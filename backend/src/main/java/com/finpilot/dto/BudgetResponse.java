package com.finpilot.dto;

import com.finpilot.entity.BudgetPeriod;

import java.math.BigDecimal;
import java.time.LocalDate;

public record BudgetResponse(
        Long id,
        Long categoryId,
        String categoryName,
        BigDecimal amountLimit,
        BudgetPeriod period,
        LocalDate startDate
) {
}
