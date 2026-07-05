package com.finpilot.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * V1__init_schema.sql's CHECK constraint requires lowercase 'weekly'/'monthly';
 * this keeps the Java enum conventionally uppercase without altering that migration.
 */
@Converter
public class BudgetPeriodConverter implements AttributeConverter<BudgetPeriod, String> {

    @Override
    public String convertToDatabaseColumn(BudgetPeriod attribute) {
        return attribute == null ? null : attribute.name().toLowerCase();
    }

    @Override
    public BudgetPeriod convertToEntityAttribute(String dbData) {
        return dbData == null ? null : BudgetPeriod.valueOf(dbData.toUpperCase());
    }
}
