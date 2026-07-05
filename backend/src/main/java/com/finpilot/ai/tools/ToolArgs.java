package com.finpilot.ai.tools;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

final class ToolArgs {

    private ToolArgs() {
    }

    static String getString(Map<String, Object> args, String key, String defaultValue) {
        Object value = args.get(key);
        return value == null ? defaultValue : value.toString();
    }

    static BigDecimal getBigDecimal(Map<String, Object> args, String key) {
        Object value = args.get(key);
        if (value == null) {
            throw new IllegalArgumentException("Missing required argument: " + key);
        }
        return new BigDecimal(value.toString());
    }

    static int getInt(Map<String, Object> args, String key, int defaultValue) {
        Object value = args.get(key);
        return value == null ? defaultValue : (int) Double.parseDouble(value.toString());
    }

    static LocalDate getDate(Map<String, Object> args, String key, LocalDate defaultValue) {
        Object value = args.get(key);
        return value == null ? defaultValue : LocalDate.parse(value.toString());
    }
}
