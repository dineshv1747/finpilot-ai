package com.finpilot.dto;

import com.finpilot.entity.BudgetPeriod;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;

public record BudgetRequest(
        Long categoryId,
        @NotNull @Positive BigDecimal amountLimit,
        @NotNull BudgetPeriod period,
        @NotNull LocalDate startDate
) {
}
