package com.finpilot.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public record ExpenseResponse(
        Long id,
        Long categoryId,
        String categoryName,
        BigDecimal amount,
        String description,
        LocalDate expenseDate,
        OffsetDateTime createdAt
) {
}
