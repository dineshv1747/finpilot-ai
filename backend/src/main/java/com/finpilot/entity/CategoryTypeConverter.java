package com.finpilot.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * V1__init_schema.sql's CHECK constraint requires lowercase 'income'/'expense';
 * this keeps the Java enum conventionally uppercase without altering that migration.
 */
@Converter
public class CategoryTypeConverter implements AttributeConverter<CategoryType, String> {

    @Override
    public String convertToDatabaseColumn(CategoryType attribute) {
        return attribute == null ? null : attribute.name().toLowerCase();
    }

    @Override
    public CategoryType convertToEntityAttribute(String dbData) {
        return dbData == null ? null : CategoryType.valueOf(dbData.toUpperCase());
    }
}
