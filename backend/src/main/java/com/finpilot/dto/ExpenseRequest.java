package com.finpilot.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ExpenseRequest(
        Long categoryId,
        @NotNull @Positive BigDecimal amount,
        @Size(max = 500) String description,
        @NotNull @PastOrPresent LocalDate expenseDate
) {
}
