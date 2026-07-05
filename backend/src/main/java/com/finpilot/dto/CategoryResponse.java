package com.finpilot.dto;

import com.finpilot.entity.CategoryType;

public record CategoryResponse(
        Long id,
        String name,
        CategoryType type,
        boolean global
) {
}
